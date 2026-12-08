package com.dantekt.roserelay

import com.dantekt.roserelay.codec.CodecRegistry
import io.netty.bootstrap.Bootstrap
import io.netty.bootstrap.ServerBootstrap
import io.netty.buffer.Unpooled
import io.netty.channel.ChannelInitializer
import io.netty.channel.nio.NioEventLoopGroup
import io.netty.channel.socket.nio.NioDatagramChannel
import org.cloudburstmc.math.vector.Vector2f
import org.cloudburstmc.math.vector.Vector3f
import org.cloudburstmc.math.vector.Vector3i
import org.cloudburstmc.netty.channel.raknet.RakChannelFactory
import org.cloudburstmc.netty.channel.raknet.RakClientChannel
import org.cloudburstmc.netty.channel.raknet.RakConstants
import org.cloudburstmc.netty.channel.raknet.config.RakChannelOption
import org.cloudburstmc.protocol.bedrock.BedrockClientSession
import org.cloudburstmc.protocol.bedrock.BedrockServerSession
import org.cloudburstmc.nbt.NbtMap
import org.cloudburstmc.protocol.bedrock.data.AuthoritativeMovementMode
import org.cloudburstmc.protocol.bedrock.data.ChatRestrictionLevel
import org.cloudburstmc.protocol.bedrock.data.GamePublishSetting
import org.cloudburstmc.protocol.bedrock.data.GameType
import org.cloudburstmc.protocol.bedrock.data.PlayerPermission
import org.cloudburstmc.protocol.bedrock.data.SpawnBiomeType
import org.cloudburstmc.protocol.bedrock.data.PacketCompressionAlgorithm
import org.cloudburstmc.protocol.bedrock.data.auth.AuthType
import org.cloudburstmc.protocol.bedrock.data.auth.CertificateChainPayload
import org.cloudburstmc.protocol.bedrock.netty.initializer.BedrockClientInitializer
import org.cloudburstmc.protocol.bedrock.netty.initializer.BedrockServerInitializer
import org.cloudburstmc.protocol.bedrock.packet.BedrockPacket
import org.cloudburstmc.protocol.bedrock.packet.BedrockPacketHandler
import org.cloudburstmc.protocol.bedrock.packet.LoginPacket
import org.cloudburstmc.protocol.bedrock.packet.NetworkSettingsPacket
import org.cloudburstmc.protocol.bedrock.packet.PlayStatusPacket
import org.cloudburstmc.protocol.bedrock.packet.RequestNetworkSettingsPacket
import org.cloudburstmc.protocol.bedrock.packet.StartGamePacket
import org.cloudburstmc.protocol.common.util.OptionalBoolean
import org.cloudburstmc.protocol.common.PacketSignal
import org.jose4j.json.internal.json_simple.JSONObject
import org.jose4j.jws.JsonWebSignature
import org.jose4j.jwt.JwtClaims
import org.jose4j.jwx.HeaderParameterNames
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.security.KeyPairGenerator
import java.util.Base64
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ThreadLocalRandom
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference











class LocalLoginIT {

    @Test
    fun test_local_login_reaches_start_game() {
        val codec = CodecRegistry.getLatestCodec()
        println("[e2e] codec=$codec (protocol=${codec.protocolVersion}, untouched)")

        val serverGroup = NioEventLoopGroup()
        val clientGroup = NioEventLoopGroup()
        val startGameLatch = CountDownLatch(1)
        val received = AtomicReference<StartGamePacket>()
        val clientSessionRef = AtomicReference<BedrockClientSession>()

        val serverChannel = ServerBootstrap()
            .group(serverGroup)
            .channelFactory(RakChannelFactory.server(NioDatagramChannel::class.java))
            .option(RakChannelOption.RAK_SUPPORTED_PROTOCOLS, intArrayOf(11))
            .option(RakChannelOption.RAK_GUID, ThreadLocalRandom.current().nextLong())
            .childOption(RakChannelOption.RAK_ORDERING_CHANNELS, 1)
            .option(
                RakChannelOption.RAK_ADVERTISEMENT,
                Unpooled.wrappedBuffer("MCPE;Local E2E Test;944;1.26.10;0;10;0;test;Survival;".toByteArray(StandardCharsets.UTF_8))
            )
            .childHandler(object : BedrockServerInitializer() {
                override fun initSession(session: BedrockServerSession) {
                    session.codec = codec
                    session.packetHandler = object : BedrockPacketHandler {
                        override fun handle(packet: RequestNetworkSettingsPacket): PacketSignal {
                            println("[e2e][server] RequestNetworkSettings(protocol=${packet.protocolVersion})")
                            val net = NetworkSettingsPacket()
                            net.compressionThreshold = 0
                            net.compressionAlgorithm = PacketCompressionAlgorithm.NONE
                            session.sendPacketImmediately(net)



                            session.setCompression(PacketCompressionAlgorithm.NONE)
                            return PacketSignal.HANDLED
                        }

                        override fun handle(packet: LoginPacket): PacketSignal {
                            println("[e2e][server] LoginPacket(protocol=${packet.protocolVersion}, " +
                                "authType=${packet.authPayload?.authType})")
                            val ok = PlayStatusPacket()
                            ok.status = PlayStatusPacket.Status.LOGIN_SUCCESS
                            session.sendPacketImmediately(ok)
                            session.sendPacketImmediately(buildStartGame())
                            println("[e2e][server] PlayStatus LOGIN_SUCCESS + StartGamePacket sent")
                            return PacketSignal.HANDLED
                        }
                    }
                    println("[e2e][server] session initialized")
                }
            })
            .bind(InetSocketAddress("127.0.0.1", 0))
            .sync()
        val port = (serverChannel.channel().localAddress() as InetSocketAddress).port
        println("[e2e][server] listening on 127.0.0.1:$port")

        try {
            val keyPair = KeyPairGenerator.getInstance("EC").apply { initialize(384) }.genKeyPair()
            val selfJwt = selfSignedJwt(keyPair, "TestPlayer")
            val skinJwt = skinJwt(keyPair)

            val connectFuture = Bootstrap()
                .group(clientGroup)
                .channelFactory(RakChannelFactory.client(NioDatagramChannel::class.java))
                .option(RakChannelOption.RAK_PROTOCOL_VERSION, codec.raknetProtocolVersion)
                .option(RakChannelOption.RAK_GUID, ThreadLocalRandom.current().nextLong())
                .option(RakChannelOption.RAK_ORDERING_CHANNELS, 1)
                .option(RakChannelOption.RAK_CONNECT_TIMEOUT, 10000L)
                .option(RakChannelOption.RAK_COMPATIBILITY_MODE, true)
                .handler(object : BedrockClientInitializer() {
                    override fun initSession(session: BedrockClientSession) {
                        session.codec = codec
                        session.packetHandler = object : BedrockPacketHandler {
                            override fun handle(packet: NetworkSettingsPacket): PacketSignal {
                                println("[e2e][client] NetworkSettings, sending offline LoginPacket...")
                                session.setCompression(PacketCompressionAlgorithm.NONE)
                                val login = LoginPacket()
                                login.protocolVersion = codec.protocolVersion
                                login.authPayload = CertificateChainPayload(listOf(selfJwt), AuthType.SELF_SIGNED)
                                login.clientJwt = skinJwt
                                session.sendPacketImmediately(login)
                                return PacketSignal.HANDLED
                            }

                            override fun handle(packet: StartGamePacket): PacketSignal {
                                println("[e2e][client] StartGamePacket received!")
                                received.set(packet)
                                startGameLatch.countDown()
                                return PacketSignal.HANDLED
                            }
                        }
                        clientSessionRef.set(session)
                    }
                })
                .connect(InetSocketAddress("127.0.0.1", port))

            assertTrue(connectFuture.await(15, TimeUnit.SECONDS) && connectFuture.isSuccess, "RakNet connect failed")
            println("[e2e][client] RakNet connected, requesting network settings...")
            val session = clientSessionRef.get() ?: error("client session not initialized")
            val req = RequestNetworkSettingsPacket()
            req.protocolVersion = codec.protocolVersion
            session.sendPacketImmediately(req)

            assertTrue(startGameLatch.await(30, TimeUnit.SECONDS), "StartGamePacket NOT received within 30s")
            val sg = received.get()!!
            println("[e2e] SUCCESS: StartGamePacket received, world=${sg.getLevelName()} entityId=${sg.runtimeEntityId}")
            assertEquals("E2E Test World", sg.getLevelName())
        } finally {
            runCatching { clientSessionRef.get()?.disconnect() }
            runCatching { serverChannel.channel().close().sync() }
            clientGroup.shutdownGracefully().sync()
            serverGroup.shutdownGracefully().sync()
        }
    }

    private fun buildStartGame(): StartGamePacket {
        return StartGamePacket().apply {
            uniqueEntityId = 1L
            runtimeEntityId = 1L
            playerGameType = GameType.SURVIVAL
            playerPosition = Vector3f.from(0f, 64f, 0f)
            rotation = Vector2f.from(0f, 0f)
            seed = 0L
            spawnBiomeType = SpawnBiomeType.DEFAULT
            setCustomBiomeName("")
            dimensionId = 0
            generatorId = 1
            levelGameType = GameType.SURVIVAL
            difficulty = 1
            defaultSpawn = Vector3i.from(0, 64, 0)
            setEducationProductionId("")
            xblBroadcastMode = GamePublishSetting.NO_MULTI_PLAY
            platformBroadcastMode = GamePublishSetting.NO_MULTI_PLAY
            defaultPlayerPermission = PlayerPermission.MEMBER
            setVanillaVersion(CodecRegistry.CURRENT_VERSION)
            chatRestrictionLevel = ChatRestrictionLevel.NONE
            setLevelId("")
            setPremiumWorldTemplateId("")
            setMultiplayerCorrelationId("")
            authoritativeMovementMode = AuthoritativeMovementMode.SERVER
            forceExperimentalGameplay = OptionalBoolean.empty()
            setServerId("")
            setScenarioId("")
            setWorldId("")
            setOwnerId("")
            setServerEngine("")
            playerPropertyData = NbtMap.EMPTY
            setWorldTemplateId(UUID(0L, 0L))
            setLevelName("E2E Test World")
        }
    }

    private fun selfSignedJwt(keyPair: java.security.KeyPair, displayName: String): String {
        val pubB64 = Base64.getEncoder().encodeToString(keyPair.public.encoded)
        val claims = JwtClaims()
        claims.setClaim("certificateAuthority", true)
        claims.setClaim("displayName", displayName)
        claims.setClaim("identity", java.util.UUID.randomUUID().toString())
        claims.setClaim("identityPublicKey", pubB64)
        claims.setExpirationTimeMinutesInTheFuture(24 * 60f)
        claims.setNotBeforeMinutesInThePast(1f)
        val jws = JsonWebSignature()
        jws.payload = claims.toJson()
        jws.key = keyPair.private
        jws.algorithmHeaderValue = "ES384"
        jws.setHeader(HeaderParameterNames.X509_URL, pubB64)
        return jws.compactSerialization
    }

    private fun skinJwt(keyPair: java.security.KeyPair): String {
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
