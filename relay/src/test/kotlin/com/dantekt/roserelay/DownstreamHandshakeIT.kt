package com.dantekt.roserelay

import com.dantekt.roserelay.address.RoseAddress
import com.dantekt.roserelay.codec.CodecRegistry
import com.dantekt.roserelay.listener.AutoCodecPacketListener
import com.dantekt.roserelay.listener.GamingPacketHandler
import com.dantekt.roserelay.listener.OnlineLoginPacketListener
import com.dantekt.roserelay.listener.TransferPacketListener
import io.netty.bootstrap.Bootstrap
import io.netty.channel.nio.NioEventLoopGroup
import io.netty.channel.socket.nio.NioDatagramChannel
import net.raphimc.minecraftauth.bedrock.BedrockAuthManager
import org.cloudburstmc.netty.channel.raknet.RakChannelFactory
import org.cloudburstmc.netty.channel.raknet.config.RakChannelOption
import org.cloudburstmc.protocol.bedrock.data.PacketCompressionAlgorithm
import org.cloudburstmc.protocol.bedrock.data.auth.AuthType
import org.cloudburstmc.protocol.bedrock.data.auth.CertificateChainPayload
import org.cloudburstmc.protocol.bedrock.data.auth.TokenPayload
import org.cloudburstmc.protocol.bedrock.netty.initializer.BedrockClientInitializer
import org.cloudburstmc.protocol.bedrock.packet.BedrockPacketHandler
import org.cloudburstmc.protocol.bedrock.packet.ClientToServerHandshakePacket
import org.cloudburstmc.protocol.bedrock.packet.DisconnectPacket
import org.cloudburstmc.protocol.bedrock.packet.LoginPacket
import org.cloudburstmc.protocol.bedrock.packet.NetworkSettingsPacket
import org.cloudburstmc.protocol.bedrock.packet.RequestNetworkSettingsPacket
import org.cloudburstmc.protocol.bedrock.packet.ServerToClientHandshakePacket
import org.cloudburstmc.protocol.bedrock.util.EncryptionUtils
import org.cloudburstmc.protocol.common.PacketSignal
import org.jose4j.json.JsonUtil
import org.jose4j.json.internal.json_simple.JSONObject
import org.jose4j.jws.JsonWebSignature
import org.jose4j.jwt.JwtClaims
import org.jose4j.jwx.HeaderParameterNames
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.net.InetSocketAddress
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.util.Base64
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ThreadLocalRandom
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference














class DownstreamHandshakeIT {

    @Test
    fun test_relay_completes_downstream_handshake_for_chain_login() {
        val clientKeyPair = KeyPairGenerator.getInstance("EC").apply { initialize(384) }.genKeyPair()
        assertTrue(
            runDownstreamLogin(
                CertificateChainPayload(fullChain(clientKeyPair), AuthType.FULL),
                clientKeyPair, "chain"
            ),
            "Relay MUST handshake a FULL chain login"
        )
    }

    @Test
    fun test_relay_completes_downstream_handshake_for_token_login() {




        val clientKeyPair = KeyPairGenerator.getInstance("EC").apply { initialize(384) }.genKeyPair()
        assertTrue(
            runDownstreamLogin(
                TokenPayload("test-multiplayer-token", AuthType.FULL),
                clientKeyPair, "token"
            ),
            "Relay MUST handshake a FULL token login"
        )
    }

    private fun runDownstreamLogin(
        authPayload: org.cloudburstmc.protocol.bedrock.data.auth.AuthPayload,
        clientKeyPair: KeyPair,
        label: String
    ): Boolean {
        val codec = CodecRegistry.getLatestCodec()
        val authManager = emptyAuthManager()

        val relayPort = java.net.ServerSocket(0).use { it.localPort }
        val relay = RoseRelay(localAddress = RoseAddress("127.0.0.1", relayPort))
        relay.capture(RoseAddress("127.0.0.1", 1)) {
            listeners.add(AutoCodecPacketListener(this))
            listeners.add(OnlineLoginPacketListener(this, authManager))
            listeners.add(TransferPacketListener(this))
            listeners.add(GamingPacketHandler(this))
        }
        println("[hs][$label] relay listening on 127.0.0.1:$relayPort, upstream=127.0.0.1:1 (closed)")

        val group = NioEventLoopGroup()
        val handshakeLatch = CountDownLatch(1)
        val handshakeOk = AtomicBoolean(false)
        val downstreamDisconnect = AtomicReference<String>()
        val sessionRef = AtomicReference<org.cloudburstmc.protocol.bedrock.BedrockClientSession>()

        try {
            val connectFuture = Bootstrap()
                .group(group)
                .channelFactory(RakChannelFactory.client(NioDatagramChannel::class.java))
                .option(RakChannelOption.RAK_PROTOCOL_VERSION, codec.raknetProtocolVersion)
                .option(RakChannelOption.RAK_GUID, ThreadLocalRandom.current().nextLong())
                .option(RakChannelOption.RAK_CONNECT_TIMEOUT, 10000L)
                .option(RakChannelOption.RAK_COMPATIBILITY_MODE, true)
                .handler(object : BedrockClientInitializer() {
                    override fun initSession(session: org.cloudburstmc.protocol.bedrock.BedrockClientSession) {
                        session.codec = codec
                        session.packetHandler = object : BedrockPacketHandler {
                            override fun handle(packet: NetworkSettingsPacket): PacketSignal {
                                println("[hs][$label][client] NetworkSettings, sending LoginPacket...")
                                session.setCompression(PacketCompressionAlgorithm.NONE)
                                val login = LoginPacket()
                                login.protocolVersion = codec.protocolVersion
                                login.authPayload = authPayload
                                login.clientJwt = skinJwt(clientKeyPair)
                                session.sendPacketImmediately(login)
                                return PacketSignal.HANDLED
                            }

                            override fun handle(packet: ServerToClientHandshakePacket): PacketSignal {
                                println("[hs][$label][client] ServerToClientHandshake received, enabling encryption...")
                                try {
                                    val parts = packet.jwt.split(".")
                                    val header = JSONObject(JsonUtil.parseJson(String(Base64.getUrlDecoder().decode(parts[0]))))
                                    val payload = JSONObject(JsonUtil.parseJson(String(Base64.getUrlDecoder().decode(parts[1]))))
                                    val relayKey = EncryptionUtils.parseKey(header["x5u"] as String)
                                    val salt: ByteArray = Base64.getDecoder().decode(payload["salt"] as String)
                                    val secret = EncryptionUtils.getSecretKey(clientKeyPair.private, relayKey, salt)
                                    session.enableEncryption(secret)
                                    session.sendPacketImmediately(ClientToServerHandshakePacket())
                                    handshakeOk.set(true)
                                    handshakeLatch.countDown()
                                    println("[hs][$label][client] encryption enabled, ClientToServerHandshake sent")
                                } catch (e: Exception) {
                                    println("[hs][$label][client] handshake FAILED: ${e.message}")
                                }
                                return PacketSignal.HANDLED
                            }

                            override fun handle(packet: DisconnectPacket): PacketSignal {
                                println("[hs][$label][client] Disconnect: ${packet.kickMessage}")
                                downstreamDisconnect.set(packet.kickMessage.toString())
                                return PacketSignal.HANDLED
                            }

                            override fun onDisconnect(reason: CharSequence) {
                                println("[hs][$label][client] onDisconnect: $reason")
                            }
                        }
                        sessionRef.set(session)
                    }
                })
                .connect(InetSocketAddress("127.0.0.1", relayPort))

            assertTrue(connectFuture.await(15, TimeUnit.SECONDS) && connectFuture.isSuccess, "RakNet connect to relay failed")
            val session = sessionRef.get() ?: error("client session not initialized")
            val req = RequestNetworkSettingsPacket()
            req.protocolVersion = codec.protocolVersion
            session.sendPacketImmediately(req)

            val got = handshakeLatch.await(30, TimeUnit.SECONDS)
            val ok = got && handshakeOk.get()
            println("[hs][$label] handshake ok=$ok (downstreamDisconnect=${downstreamDisconnect.get()})")
            return ok
        } finally {
            runCatching { sessionRef.get()?.disconnect() }
            runCatching { relay.stop() }
            group.shutdownGracefully().sync()
        }
    }








    private fun emptyAuthManager(): BedrockAuthManager {
        val unsafeField = sun.misc.Unsafe::class.java.getDeclaredField("theUnsafe")
        unsafeField.isAccessible = true
        val unsafe = unsafeField.get(null) as sun.misc.Unsafe
        val authManager = unsafe.allocateInstance(BedrockAuthManager::class.java) as BedrockAuthManager
        val emptyChain = net.raphimc.minecraftauth.util.holder.Holder<
            net.raphimc.minecraftauth.bedrock.model.MinecraftCertificateChain>(
            net.raphimc.minecraftauth.util.holder.IoSupplier { throw java.io.IOException("test has no credentials") }
        )
        val chainField = BedrockAuthManager::class.java.getDeclaredField("minecraftCertificateChain")
        unsafe.putObject(authManager, unsafe.objectFieldOffset(chainField), emptyChain)
        return authManager
    }

    private fun fullChain(keyPair: KeyPair): List<String> {
        val pubB64 = Base64.getEncoder().encodeToString(keyPair.public.encoded)
        return List(3) {
            val claims = JwtClaims()
            claims.setClaim("certificateAuthority", true)
            claims.setClaim("identityPublicKey", pubB64)
            claims.setClaim("displayName", "HsTestPlayer")
            claims.setClaim("identity", UUID.randomUUID().toString())
            claims.setExpirationTimeMinutesInTheFuture(24 * 60f)
            claims.setNotBeforeMinutesInThePast(1f)
            val jws = JsonWebSignature()
            jws.payload = claims.toJson()
            jws.key = keyPair.private
            jws.algorithmHeaderValue = "ES384"
            jws.setHeader(HeaderParameterNames.X509_URL, pubB64)
            jws.compactSerialization
        }
    }

    private fun skinJwt(keyPair: KeyPair): String {
        val pubB64 = Base64.getEncoder().encodeToString(keyPair.public.encoded)
        val skin = JSONObject()
        skin["DeviceOS"] = 1
        skin["GameVersion"] = CodecRegistry.CURRENT_VERSION
        skin["SkinId"] = "Standard_Steve"
        skin["SkinData"] = Base64.getEncoder().encodeToString(ByteArray(8 * 8 * 4))
        skin["SkinImageWidth"] = 8
        skin["SkinImageHeight"] = 8
        val jws = JsonWebSignature()
        jws.algorithmHeaderValue = "ES384"
        jws.setHeader(HeaderParameterNames.X509_URL, pubB64)
        jws.payload = skin.toJSONString()
        jws.key = keyPair.private
        return jws.compactSerialization
    }
}
