package com.dantekt.roserelay

import com.dantekt.roserelay.RoseRelaySession.ClientSession
import com.dantekt.roserelay.address.RoseAddress
import com.dantekt.roserelay.address.disableJvmDnsCache
import com.dantekt.roserelay.address.freshSocketAddress
import com.dantekt.roserelay.address.freshSocketAddress
import com.dantekt.roserelay.codec.CodecRegistry
import com.dantekt.roserelay.config.ServerConfig
import com.dantekt.roserelay.connection.ConnectionManager
import com.dantekt.roserelay.logger.PacketLogger
import com.dantekt.roserelay.logger.RakNetDatagramLogger
import io.netty.bootstrap.ServerBootstrap
import io.netty.channel.Channel
import io.netty.channel.ChannelFuture
import io.netty.channel.ChannelOption
import io.netty.channel.nio.NioEventLoopGroup
import io.netty.channel.socket.nio.NioDatagramChannel
import kotlinx.coroutines.*
import org.cloudburstmc.netty.channel.raknet.RakChannelFactory
import org.cloudburstmc.netty.channel.raknet.config.RakChannelOption
import org.cloudburstmc.netty.handler.codec.raknet.server.RakServerRateLimiter
import org.cloudburstmc.protocol.bedrock.BedrockPeer
import org.cloudburstmc.protocol.bedrock.BedrockPong
import org.cloudburstmc.protocol.bedrock.PacketDirection
import org.cloudburstmc.protocol.bedrock.codec.BedrockCodec
import org.cloudburstmc.protocol.bedrock.netty.initializer.BedrockChannelInitializer
import java.util.concurrent.TimeUnit
import kotlin.random.Random

class RoseRelay(
    val localAddress: RoseAddress = RoseAddress("0.0.0.0", 19132),
    val advertisement: BedrockPong = DefaultAdvertisement,
    val serverConfig: ServerConfig = ServerConfig()
) {

    companion object {

        val DefaultCodec: BedrockCodec
            get() = CodecRegistry.getLatestCodec()

        val DefaultAdvertisement: BedrockPong
            get() = BedrockPong()
                .edition("MCPE")
                .gameType("Survival")
                .version(DefaultCodec.minecraftVersion)
                .protocolVersion(DefaultCodec.protocolVersion)
                .motd("Rose Relay")
                .playerCount(0)
                .maximumPlayerCount(20)
                .subMotd("Rose Relay")
                .nintendoLimited(false)
    }

    val isRunning: Boolean
        get() = channelFuture != null && (serverChannel?.isOpen == true)

    private var channelFuture: ChannelFuture? = null
    private var serverChannel: Channel? = null
    private var parentChannel: Channel? = null
    private var bossGroup: NioEventLoopGroup? = null

    var roseRelaySession: RoseRelaySession? = null
        internal set
    internal var connectionManager: ConnectionManager? = null

    var remoteAddress: RoseAddress? = null
        internal set







    var onSessionDisconnected: (() -> Unit)? = null

    fun capture(
        remoteAddress: RoseAddress = RoseAddress("geo.hivebedrock.network", 19132),
        onSessionCreated: RoseRelaySession.() -> Unit
    ): RoseRelay {
        if (isRunning) return this

        disableJvmDnsCache()
        this.remoteAddress = remoteAddress

        advertisement
            .ipv4Port(localAddress.port)
            .ipv6Port(localAddress.port)

        val group = NioEventLoopGroup()
        bossGroup = group

        ServerBootstrap()
            .group(group)
            .channelFactory(RakChannelFactory.server(NioDatagramChannel::class.java))
            .option(ChannelOption.SO_REUSEADDR, true)
            .childOption(ChannelOption.SO_REUSEADDR, true)
            .option(RakChannelOption.RAK_ADVERTISEMENT, advertisement.toByteBuf())
            .option(RakChannelOption.RAK_GUID, Random.nextLong())
            .childHandler(object : BedrockChannelInitializer<RoseRelaySession.ServerSession>() {

                override fun createSession0(peer: BedrockPeer, subClientId: Int): RoseRelaySession.ServerSession {
                    return RoseRelaySession(peer, subClientId, this@RoseRelay)
                        .also {
                            roseRelaySession = it
                            connectionManager = ConnectionManager(it, serverConfig)
                            it.onSessionCreated()
                        }
                        .server
                }

                override fun initSession(session: RoseRelaySession.ServerSession) {}

                override fun preInitChannel(channel: Channel) {
                    channel.attr(PacketDirection.ATTRIBUTE).set(PacketDirection.CLIENT_BOUND)
                    super.preInitChannel(channel)
                }
            })
            .localAddress(localAddress.freshSocketAddress())
            .bind()
            .awaitUninterruptibly()
            .also {
                it.channel().pipeline().remove(RakServerRateLimiter.NAME)
                runCatching {

                    it.channel().parent()?.pipeline()?.addFirst(
                        "roseDatagramLogger",
                        RakNetDatagramLogger("CLIENT->RELAY", "RELAY->CLIENT")
                    )
                }
                serverChannel = it.channel()
                parentChannel = it.channel().parent()
                channelFuture = it
            }

        return this
    }

    internal fun connectToServer(onSessionCreated: ClientSession.() -> Unit) {
        val manager = connectionManager ?: throw IllegalStateException("Connection manager not initialized")
        val address = remoteAddress ?: throw IllegalStateException("Remote address not set")

        CoroutineScope(Dispatchers.IO).launch {
            val result = manager.connectToServer(address, onSessionCreated)
            if (result.isFailure) {
                PacketLogger.event("upstream connect failed: ${result.exceptionOrNull()?.message}")


                runCatching { manager.cleanup() }
                roseRelaySession?.listeners?.forEach { listener ->
                    runCatching { listener.onDisconnect("Connection failed: ${result.exceptionOrNull()?.message}") }
                }
            }
        }
    }

    suspend fun connectToServerAsync(onSessionCreated: ClientSession.() -> Unit): Result<ClientSession> {
        val manager = connectionManager ?: return Result.failure(IllegalStateException("Connection manager not initialized"))
        val address = remoteAddress ?: return Result.failure(IllegalStateException("Remote address not set"))
        return manager.connectToServer(address, onSessionCreated)
    }







    fun stop() {

        onSessionDisconnected = null

        runCatching { connectionManager?.cleanup() }
        runCatching { connectionManager?.awaitRelease(2000L) }

        runCatching { roseRelaySession?.client?.disconnect() }
        runCatching { roseRelaySession?.server?.disconnect() }

        runCatching {
            serverChannel?.takeIf { it.isOpen }?.close()?.await(1500L, TimeUnit.MILLISECONDS)
        }
        runCatching {
            parentChannel?.takeIf { it.isOpen }?.close()?.await(1500L, TimeUnit.MILLISECONDS)
        }
        channelFuture = null
        serverChannel = null
        parentChannel = null

        runCatching {
            bossGroup?.shutdownGracefully(0, 2, TimeUnit.SECONDS)
            bossGroup?.terminationFuture()?.await(2500L, TimeUnit.MILLISECONDS)
        }
        bossGroup = null

        roseRelaySession = null
        connectionManager = null

        PacketLogger.event("relay stopped, local port ${localAddress.port} released")
    }
}
