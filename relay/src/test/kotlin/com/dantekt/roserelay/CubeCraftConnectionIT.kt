package com.dantekt.roserelay

import com.dantekt.roserelay.address.RoseAddress
import com.dantekt.roserelay.codec.CodecRegistry
import com.dantekt.roserelay.util.AuthUtils
import com.dantekt.roserelay.util.refresh
import io.netty.bootstrap.Bootstrap
import io.netty.buffer.ByteBufUtil
import io.netty.buffer.Unpooled
import io.netty.channel.ChannelInitializer
import io.netty.channel.nio.NioEventLoopGroup
import io.netty.channel.socket.nio.NioDatagramChannel
import java.io.File
import net.raphimc.minecraftauth.MinecraftAuth
import net.raphimc.minecraftauth.bedrock.BedrockAuthManager
import org.cloudburstmc.netty.channel.raknet.RakChannelFactory
import org.cloudburstmc.netty.channel.raknet.RakClientChannel
import org.cloudburstmc.netty.channel.raknet.RakConstants
import org.cloudburstmc.netty.channel.raknet.config.RakChannelOption
import org.cloudburstmc.protocol.bedrock.data.PacketCompressionAlgorithm
import org.cloudburstmc.protocol.bedrock.netty.initializer.BedrockClientInitializer
import org.cloudburstmc.protocol.bedrock.packet.BedrockPacketHandler
import org.cloudburstmc.protocol.bedrock.packet.ClientToServerHandshakePacket
import org.cloudburstmc.protocol.bedrock.packet.DisconnectPacket
import org.cloudburstmc.protocol.bedrock.packet.LoginPacket
import org.cloudburstmc.protocol.bedrock.packet.NetworkSettingsPacket
import org.cloudburstmc.protocol.common.PacketSignal
import org.cloudburstmc.protocol.bedrock.packet.PlayStatusPacket
import org.cloudburstmc.protocol.bedrock.packet.RequestNetworkSettingsPacket
import org.cloudburstmc.protocol.bedrock.packet.ResourcePackClientResponsePacket
import org.cloudburstmc.protocol.bedrock.packet.ResourcePacksInfoPacket
import org.cloudburstmc.protocol.bedrock.packet.ResourcePackStackPacket
import org.cloudburstmc.protocol.bedrock.packet.ServerToClientHandshakePacket
import org.cloudburstmc.protocol.bedrock.packet.StartGamePacket
import org.cloudburstmc.protocol.bedrock.packet.TransferPacket
import org.cloudburstmc.protocol.bedrock.util.EncryptionUtils
import org.jose4j.json.JsonUtil
import org.jose4j.json.internal.json_simple.JSONObject
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Test
import java.net.InetSocketAddress
import java.util.Base64
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ThreadLocalRandom
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference






class CubeCraftConnectionIT {

    companion object {
        const val HOST = "play.cubecraft.net"
        const val PORT = 19132
        const val SESSION_FILE_NAME = "bedrockSession.json"
        const val RAKNET_VERSION: Int = 11

        fun expectedMagicHex(): String =
            ByteBufUtil.hexDump(Unpooled.wrappedBuffer(RakConstants.DEFAULT_UNCONNECTED_MAGIC))
    }

    @Test
    fun test_raknet_handshake() {
        println("[raknet] target=$HOST:$PORT raknetVersion=$RAKNET_VERSION")
        println("[raknet] expected RakMagic=${expectedMagicHex()}")
        val group = NioEventLoopGroup()
        try {
            val future = Bootstrap()
                .group(group)
                .channelFactory(RakChannelFactory.client(NioDatagramChannel::class.java))
                .option(RakChannelOption.RAK_PROTOCOL_VERSION, RAKNET_VERSION)
                .option(RakChannelOption.RAK_GUID, ThreadLocalRandom.current().nextLong())
                .option(RakChannelOption.RAK_MTU, RakConstants.MAXIMUM_MTU_SIZE)
                .option(RakChannelOption.RAK_ORDERING_CHANNELS, 1)
                .option(RakChannelOption.RAK_CONNECT_TIMEOUT, 15000L)
                .option(RakChannelOption.RAK_COMPATIBILITY_MODE, true)
                .handler(object : ChannelInitializer<RakClientChannel>() {
                    override fun initChannel(ch: RakClientChannel) {
                        println("[raknet] client channel initialized: ${ch.localAddress()} -> ${ch.remoteAddress()}")
                    }
                })
                .connect(InetSocketAddress(HOST, PORT))

            val done = future.await(30, TimeUnit.SECONDS)
            if (!done || !future.isSuccess) {
                val cause = future.cause()
                if (cause != null && cause.message?.contains("RakMagic does not match") == true) {
                    println("[raknet] FAILURE: RakMagic does not match. Expected magic=${expectedMagicHex()}. " +
                        "The offending datagram did not carry the standard 16-byte RakNet offline magic " +
                        "right after the packet id. See raw bytes above (if logged by pipeline).")
                }
                fail<String>("[raknet] handshake FAILED: ${cause?.javaClass?.name}: ${cause?.message}")
            }
            val channel = future.channel()
            println("[raknet] handshake COMPLETE: connected=${channel.isActive} remoteGuid=" +
                channel.config().getOption(RakChannelOption.RAK_REMOTE_GUID))
            assertTrue(channel.isActive, "channel must be active after handshake")
            channel.close().sync()
            println("[raknet] channel closed cleanly")
        } finally {
            group.shutdownGracefully().sync()
        }
    }

    @Test
    fun test_unauthenticated_probe() {




        val codec = CodecRegistry.getLatestCodec()
        println("[probe] target=$HOST:$PORT protocol=${codec.protocolVersion} mc=${codec.minecraftVersion}")
        val group = NioEventLoopGroup()
        val done = CountDownLatch(1)
        val outcome = AtomicReference<String>("none")
        val sessionRef = AtomicReference<org.cloudburstmc.protocol.bedrock.BedrockClientSession>()
        try {
            val keyPair = java.security.KeyPairGenerator.getInstance("EC").apply { initialize(384) }.genKeyPair()
            val connectFuture = Bootstrap()
                .group(group)
                .channelFactory(RakChannelFactory.client(NioDatagramChannel::class.java))
                .option(RakChannelOption.RAK_PROTOCOL_VERSION, codec.raknetProtocolVersion)
                .option(RakChannelOption.RAK_GUID, ThreadLocalRandom.current().nextLong())
                .option(RakChannelOption.RAK_CONNECT_TIMEOUT, 20000L)
                .option(RakChannelOption.RAK_SESSION_TIMEOUT, 30000L)
                .option(RakChannelOption.RAK_COMPATIBILITY_MODE, true)
                .handler(object : BedrockClientInitializer() {
                    override fun initSession(session: org.cloudburstmc.protocol.bedrock.BedrockClientSession) {
                        session.codec = codec
                        session.packetHandler = object : BedrockPacketHandler {
                            override fun handle(packet: NetworkSettingsPacket): PacketSignal {
                                println("[probe] <- NetworkSettings threshold=${packet.compressionThreshold} algo=${packet.compressionAlgorithm}")
                                if (packet.compressionThreshold > 0) session.setCompression(packet.compressionAlgorithm)
                                else session.setCompression(PacketCompressionAlgorithm.NONE)
                                val login = LoginPacket()
                                login.protocolVersion = codec.protocolVersion
                                login.authPayload = org.cloudburstmc.protocol.bedrock.data.auth.CertificateChainPayload(
                                    listOf(selfSignedJwt(keyPair)), org.cloudburstmc.protocol.bedrock.data.auth.AuthType.SELF_SIGNED
                                )
                                login.clientJwt = skinJwt(keyPair)
                                session.sendPacketImmediately(login)
                                println("[probe] -> LoginPacket SELF_SIGNED sent")
                                return PacketSignal.HANDLED
                            }
                            override fun handle(packet: PlayStatusPacket): PacketSignal {
                                println("[probe] <- PlayStatus ${packet.status}")
                                outcome.set("playstatus:${packet.status}")
                                return PacketSignal.HANDLED
                            }
                            override fun handle(packet: DisconnectPacket): PacketSignal {
                                println("[probe] <- Disconnect kick='${packet.kickMessage}'")
                                outcome.set("disconnect:${packet.kickMessage}")
                                done.countDown()
                                return PacketSignal.HANDLED
                            }
                            override fun handle(packet: TransferPacket): PacketSignal {
                                println("[probe] <- Transfer ${packet.address}:${packet.port}")
                                outcome.set("transfer:${packet.address}:${packet.port}")
                                done.countDown()
                                return PacketSignal.HANDLED
                            }
                            override fun handle(packet: ResourcePacksInfoPacket): PacketSignal {
                                println("[probe] <- ResourcePacksInfo")
                                outcome.set("resourcepacks")
                                done.countDown()
                                return PacketSignal.HANDLED
                            }
                            override fun handle(packet: StartGamePacket): PacketSignal {
                                println("[probe] <- StartGame world=${packet.levelName}")
                                outcome.set("startgame")
                                done.countDown()
                                return PacketSignal.HANDLED
                            }
                            override fun onDisconnect(reason: CharSequence) {
                                println("[probe] onDisconnect: $reason")
                                outcome.compareAndSet("none", "silent:$reason")
                                done.countDown()
                            }
                        }
                        sessionRef.set(session)
                    }
                })
                .connect(InetSocketAddress(HOST, PORT))
            assertTrue(connectFuture.await(30, TimeUnit.SECONDS) && connectFuture.isSuccess, "[probe] RakNet connect FAILED")
            val s = sessionRef.get() ?: error("[probe] session not initialized")
            val req = RequestNetworkSettingsPacket()
            req.protocolVersion = codec.protocolVersion
            s.sendPacketImmediately(req)
            println("[probe] -> RequestNetworkSettings protocol=${codec.protocolVersion}")
            done.await(45, TimeUnit.SECONDS)
            println("[probe] OUTCOME=${outcome.get()}")
        } finally {
            runCatching { sessionRef.get()?.disconnect() }
            group.shutdownGracefully().sync()
        }
    }

    private fun selfSignedJwt(keyPair: java.security.KeyPair): String {
        val pubB64 = java.util.Base64.getEncoder().encodeToString(keyPair.public.encoded)
        val claims = org.jose4j.jwt.JwtClaims()
        claims.setClaim("certificateAuthority", true)
        claims.setClaim("displayName", "ProbePlayer")
        claims.setClaim("identity", java.util.UUID.randomUUID().toString())
        claims.setClaim("identityPublicKey", pubB64)
        claims.setExpirationTimeMinutesInTheFuture(24 * 60f)
        claims.setNotBeforeMinutesInThePast(1f)
        val jws = org.jose4j.jws.JsonWebSignature()
        jws.payload = claims.toJson()
        jws.key = keyPair.private
        jws.algorithmHeaderValue = "ES384"
        jws.setHeader(org.jose4j.jwx.HeaderParameterNames.X509_URL, pubB64)
        return jws.compactSerialization
    }

    private fun skinJwt(keyPair: java.security.KeyPair): String {
        val pubB64 = java.util.Base64.getEncoder().encodeToString(keyPair.public.encoded)
        val skin = JSONObject()
        skin["DeviceOS"] = 1
        skin["GameVersion"] = CodecRegistry.CURRENT_VERSION
        skin["SkinId"] = "Standard_Steve"
        skin["SkinData"] = java.util.Base64.getEncoder().encodeToString(ByteArray(8 * 8 * 4))
        skin["SkinImageWidth"] = 8
        skin["SkinImageHeight"] = 8
        skin["ServerAddress"] = "$HOST:$PORT"
        val jws = org.jose4j.jws.JsonWebSignature()
        jws.algorithmHeaderValue = "ES384"
        jws.setHeader(org.jose4j.jwx.HeaderParameterNames.X509_URL, pubB64)
        jws.payload = skin.toJSONString()
        jws.key = keyPair.private
        return jws.compactSerialization
    }

    @Test
    fun test_cubecraft_connection_success() {

        val candidates = listOf(
            File(SESSION_FILE_NAME),
            File("../$SESSION_FILE_NAME"),
            File(System.getProperty("user.dir"), SESSION_FILE_NAME)
        )
        println("[login] searching $SESSION_FILE_NAME in: ${candidates.map { it.absolutePath }}")
        val sessionFile = candidates.firstOrNull { it.isFile }
            ?: error("[login] BLOCKED: $SESSION_FILE_NAME not found. " +
                "Real Xbox Live credentials are required for CubeCraft (online-mode server). " +
                "Generating fake tokens is forbidden, so the login cannot proceed. " +
                "Place a valid $SESSION_FILE_NAME next to the relay module and re-run.")
        println("[login] session file found: ${sessionFile.absolutePath} (${sessionFile.length()} bytes)")

        val json = com.google.gson.JsonParser.parseString(sessionFile.readText()).asJsonObject
        var authManager = BedrockAuthManager.fromJson(
            MinecraftAuth.createHttpClient(), CodecRegistry.CURRENT_VERSION, json
        )
        println("[login] session parsed via BedrockAuthManager.fromJson, gameVersion=${CodecRegistry.CURRENT_VERSION}")

        val chain = authManager.minecraftCertificateChain
        if (chain.hasValue() && chain.cached.isExpired) {
            println("[login] certificate chain expired, refreshing against live Microsoft servers...")
            try {
                authManager = authManager.refresh()
                println("[login] chain refreshed OK")
            } catch (e: Exception) {
                fail<String>("[login] chain expired and refresh FAILED (real network call): ${e.message}")
            }
        } else {
            println("[login] certificate chain present and not expired")
        }





        val codec = CodecRegistry.getLatestCodec()
        println("[login] using library codec: $codec (protocol=${codec.protocolVersion}, raknet=${codec.raknetProtocolVersion})")
        var target = RoseAddress(HOST, PORT)
        var attempt = 0
        val maxTransfers = 5
        var finalStartGame: StartGamePacket? = null
        var lastDisconnect: String? = null
        var lastPlayStatus: String? = null

        while (attempt <= maxTransfers && finalStartGame == null) {
            attempt++
            println("[login] attempt $attempt/$maxTransfers target=${target.hostName}:${target.port}")
            val result = loginOnce(codec, authManager, target)
            if (result.startGame != null) {
                finalStartGame = result.startGame
                lastPlayStatus = result.playStatus
                break
            }
            lastDisconnect = result.disconnect
            lastPlayStatus = result.playStatus
            if (result.transfer != null) {
                println("[login] following Transfer to ${result.transfer.hostName}:${result.transfer.port}")
                target = result.transfer
                continue
            }
            fail<String>("[login] FAILED on ${target.hostName}:${target.port}: " +
                "StartGamePacket NOT received. " +
                "disconnect=${result.disconnect} playStatus=${result.playStatus}. " +
                "Task criterion not met — no success is claimed.")
        }

        val startGame = finalStartGame
            ?: error("[login] FAILED after $attempt attempt(s): StartGamePacket NOT received. " +
                "disconnect=$lastDisconnect playStatus=$lastPlayStatus. " +
                "Task criterion not met — no success is claimed.")
        println("[login] SUCCESS: StartGamePacket received, world=${startGame.levelName} " +
            "entityId=${startGame.runtimeEntityId} gamemode=${startGame.playerGameType}")
        assertTrue(true)
    }

    private data class LoginResult(
        val startGame: StartGamePacket?,
        val transfer: RoseAddress?,
        val disconnect: String?,
        val playStatus: String?
    )

    private fun loginOnce(
        codec: org.cloudburstmc.protocol.bedrock.codec.BedrockCodec,
        authManager: BedrockAuthManager,
        remote: RoseAddress
    ): LoginResult {
        val group = NioEventLoopGroup()
        val latch = CountDownLatch(1)
        val startGamePacket = AtomicReference<StartGamePacket>()
        val transferTarget = AtomicReference<RoseAddress>()
        val disconnectReason = AtomicReference<String>()
        val playStatus = AtomicReference<String>()
        val sessionRef = AtomicReference<org.cloudburstmc.protocol.bedrock.BedrockClientSession>()

        try {
            val connectFuture = Bootstrap()
                .group(group)
                .channelFactory(RakChannelFactory.client(NioDatagramChannel::class.java))
                .option(RakChannelOption.RAK_PROTOCOL_VERSION, codec.raknetProtocolVersion)
                .option(RakChannelOption.RAK_GUID, ThreadLocalRandom.current().nextLong())
                .option(RakChannelOption.RAK_CONNECT_TIMEOUT, 20000L)
                .option(RakChannelOption.RAK_SESSION_TIMEOUT, 30000L)
                .option(RakChannelOption.RAK_COMPATIBILITY_MODE, true)
                .handler(object : BedrockClientInitializer() {
                    override fun initSession(session: org.cloudburstmc.protocol.bedrock.BedrockClientSession) {
                        session.codec = codec
                        session.packetHandler = cubecraftHandler(
                            sessionRef, authManager, remote, latch, startGamePacket,
                            transferTarget, disconnectReason, playStatus
                        )
                        sessionRef.set(session)
                        println("[login] bedrock session initialized, codec=${codec.protocolVersion}")
                    }
                })
                .connect(InetSocketAddress(remote.hostName, remote.port))

            val connected = connectFuture.await(30, TimeUnit.SECONDS) && connectFuture.isSuccess
            if (!connected) {
                return LoginResult(null, null, "RakNet connect FAILED: ${connectFuture.cause()?.message}", playStatus.get())
            }
            println("[login] RakNet connected to ${remote.hostName}:${remote.port}, sending RequestNetworkSettings...")

            val session = sessionRef.get()
                ?: return LoginResult(null, null, "session was not initialized by pipeline", playStatus.get())
            val request = RequestNetworkSettingsPacket()
            request.protocolVersion = codec.protocolVersion
            session.sendPacketImmediately(request)
            println("[login] RequestNetworkSettings sent (protocol=${codec.protocolVersion}), state=LOGIN, awaiting StartGamePacket...")

            latch.await(60, TimeUnit.SECONDS)
            return LoginResult(startGamePacket.get(), transferTarget.get(), disconnectReason.get(), playStatus.get())
        } finally {
            runCatching { sessionRef.get()?.disconnect() }
            group.shutdownGracefully().sync()
        }
    }

    private fun cubecraftHandler(
        sessionRef: AtomicReference<org.cloudburstmc.protocol.bedrock.BedrockClientSession>,
        authManager: BedrockAuthManager,
        remote: RoseAddress,
        startGameLatch: CountDownLatch,
        startGamePacket: AtomicReference<StartGamePacket>,
        transferTarget: AtomicReference<RoseAddress>,
        disconnectReason: AtomicReference<String>,
        playStatus: AtomicReference<String>
    ): BedrockPacketHandler = object : BedrockPacketHandler {
        override fun handle(packet: NetworkSettingsPacket): PacketSignal {
            println("[login] NetworkSettings: compressionThreshold=${packet.compressionThreshold} algorithm=${packet.compressionAlgorithm}")
            val session = sessionRef.get() ?: return PacketSignal.HANDLED
            if (packet.compressionThreshold > 0) session.setCompression(packet.compressionAlgorithm)
            else session.setCompression(PacketCompressionAlgorithm.NONE)
            try {
                val skinJwt = AuthUtils.fetchOnlineSkinData(
                    authManager, minimalSkinData(), remote
                )
                val login = LoginPacket()
                login.protocolVersion = session.codec.protocolVersion
                login.authPayload = AuthUtils.fetchLoginAuth(authManager)
                login.clientJwt = skinJwt
                session.sendPacketImmediately(login)
                println("[login] LoginPacket sent (multiplayer token from $SESSION_FILE_NAME), state=ENCRYPTION?")
            } catch (e: Throwable) {
                disconnectReason.set("login-build-failure: ${e.message}")
                println("[login] failed to build LoginPacket: ${e.message}")
            }
            return PacketSignal.HANDLED
        }

        override fun handle(packet: ServerToClientHandshakePacket): PacketSignal {
            println("[login] ServerToClientHandshake received, enabling encryption...")
            try {
                val parts = packet.jwt.split(".")
                require(parts.size == 3) { "Invalid JWT format" }
                val header = JSONObject(JsonUtil.parseJson(String(Base64.getUrlDecoder().decode(parts[0]))))
                val payload = JSONObject(JsonUtil.parseJson(String(Base64.getUrlDecoder().decode(parts[1]))))
                val serverKey = EncryptionUtils.parseKey(header["x5u"] as String)
                val salt: ByteArray = Base64.getDecoder().decode(payload["salt"] as String)
                val key = EncryptionUtils.getSecretKey(authManager.sessionKeyPair.private, serverKey, salt)
                sessionRef.get()?.enableEncryption(key)
                sessionRef.get()?.sendPacketImmediately(ClientToServerHandshakePacket())
                println("[login] encryption enabled, ClientToServerHandshake sent, state=PLAY (awaiting StartGame)")
            } catch (e: Exception) {
                disconnectReason.set("handshake-failure: ${e.message}")
                println("[login] encryption handshake FAILED: ${e.message}")
            }
            return PacketSignal.HANDLED
        }

        override fun handle(packet: StartGamePacket): PacketSignal {
            println("[login] StartGamePacket received!")
            startGamePacket.set(packet)
            startGameLatch.countDown()
            return PacketSignal.HANDLED
        }

        override fun handle(packet: PlayStatusPacket): PacketSignal {
            println("[login] PlayStatus: ${packet.status}")
            playStatus.set(packet.status.name)
            return PacketSignal.HANDLED
        }

        override fun handle(packet: ResourcePacksInfoPacket): PacketSignal {
            println("[login] ResourcePacksInfo: ${packet.behaviorPackInfos.size} behavior + " +
                "${packet.resourcePackInfos.size} resource packs, forcedToAccept=${packet.isForcedToAccept}")
            val response = ResourcePackClientResponsePacket()
            response.status = ResourcePackClientResponsePacket.Status.HAVE_ALL_PACKS
            sessionRef.get()?.sendPacketImmediately(response)
            println("[login] answered HAVE_ALL_PACKS")
            return PacketSignal.HANDLED
        }

        override fun handle(packet: ResourcePackStackPacket): PacketSignal {
            println("[login] ResourcePackStack received, answering COMPLETED...")
            val response = ResourcePackClientResponsePacket()
            response.status = ResourcePackClientResponsePacket.Status.COMPLETED
            sessionRef.get()?.sendPacketImmediately(response)
            return PacketSignal.HANDLED
        }

        override fun handle(packet: DisconnectPacket): PacketSignal {
            println("[login] DisconnectPacket: ${packet.kickMessage}")
            disconnectReason.set(packet.kickMessage.toString())
            startGameLatch.countDown()
            return PacketSignal.HANDLED
        }

        override fun handle(packet: TransferPacket): PacketSignal {
            println("[login] TransferPacket: ${packet.address}:${packet.port}")
            transferTarget.set(RoseAddress(packet.address, packet.port))
            startGameLatch.countDown()
            return PacketSignal.HANDLED
        }

        override fun onDisconnect(reason: CharSequence) {
            println("[login] channel disconnected: $reason")
            if (disconnectReason.get() == null) disconnectReason.set(reason.toString())
            startGameLatch.countDown()
        }
    }


    private fun minimalSkinData(): JSONObject {
        val skinBytes = ByteArray(64 * 64 * 4)
        val o = JSONObject()
        o["DeviceModel"] = "RoseRelay-IT"
        o["DeviceOS"] = 1
        o["GameVersion"] = CodecRegistry.CURRENT_VERSION
        o["GuiScale"] = 0
        o["LanguageCode"] = "en_US"
        o["CurrentInputMode"] = 0
        o["DefaultInputMode"] = 0
        o["ADRole"] = 0
        o["SkinId"] = "Standard_Steve"
        o["SkinData"] = Base64.getEncoder().encodeToString(skinBytes)
        o["SkinImageWidth"] = 64
        o["SkinImageHeight"] = 64
        o["SkinResourcePatch"] = Base64.getEncoder().encodeToString("{}".toByteArray())
        o["SkinGeometryData"] = Base64.getEncoder().encodeToString("null".toByteArray())
        o["SkinGeometryDataEngineVersion"] = "0.0.0"
        o["AnimatedImageData"] = "[]"
        o["PersonaPieces"] = "[]"
        o["PieceTintColors"] = "[]"
        o["IsEditorMode"] = false
        o["OverrideSkin"] = true
        return o
    }
}
