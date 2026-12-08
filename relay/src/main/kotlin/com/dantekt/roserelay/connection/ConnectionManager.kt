package com.dantekt.roserelay.connection

import com.dantekt.roserelay.RoseRelaySession
import com.dantekt.roserelay.address.RoseAddress
import com.dantekt.roserelay.address.resolveFreshAddresses
import com.dantekt.roserelay.client.ClientIdentification
import com.dantekt.roserelay.config.ServerConfig
import com.dantekt.roserelay.logger.PacketLogger
import com.dantekt.roserelay.logger.RakNetDatagramLogger
import io.netty.channel.Channel
import io.netty.channel.nio.NioEventLoopGroup
import io.netty.channel.socket.nio.NioDatagramChannel
import kotlinx.coroutines.*
import java.net.InetSocketAddress
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import org.cloudburstmc.netty.channel.raknet.RakChannelFactory
import org.cloudburstmc.netty.channel.raknet.config.RakChannelOption
import org.cloudburstmc.protocol.bedrock.BedrockPeer
import org.cloudburstmc.protocol.bedrock.PacketDirection
import org.cloudburstmc.protocol.bedrock.netty.initializer.BedrockChannelInitializer
import io.netty.bootstrap.Bootstrap

class ConnectionManager(
    private val roseRelaySession: RoseRelaySession,
    private val serverConfig: ServerConfig = ServerConfig()
) {

    private var isConnecting = false
    private var eventLoopGroup: NioEventLoopGroup? = null

    @Volatile
    private var activeChannel: Channel? = null






    fun cleanup() {
        isConnecting = false
        runCatching { roseRelaySession.client?.disconnect() }
        runCatching { activeChannel?.takeIf { it.isOpen }?.close() }
        activeChannel = null
        runCatching { eventLoopGroup?.shutdownGracefully(0, 2, TimeUnit.SECONDS) }
    }





    fun awaitRelease(timeoutMs: Long = 3000L) {
        try {
            activeChannel?.closeFuture()?.await(timeoutMs, TimeUnit.MILLISECONDS)
        } catch (_: Exception) {
        }
        try {
            eventLoopGroup?.terminationFuture()?.await(timeoutMs, TimeUnit.MILLISECONDS)
        } catch (_: Exception) {
        }
        if (eventLoopGroup?.isTerminated == true) {
            eventLoopGroup = null
        }
        activeChannel = null
    }

    suspend fun connectToServer(
        remoteAddress: RoseAddress,
        onSessionCreated: RoseRelaySession.ClientSession.() -> Unit
    ): Result<RoseRelaySession.ClientSession> = withContext(Dispatchers.IO) {

        if (isConnecting) {
            return@withContext Result.failure(IllegalStateException("Already connecting to a server"))
        }

        isConnecting = true

        try {
            var lastException: Exception? = null

            for (attempt in 0 until serverConfig.maxRetryAttempts) {


                val candidates = runCatching { remoteAddress.resolveFreshAddresses() }
                    .getOrNull().orEmpty()
                    .map { InetSocketAddress(it, remoteAddress.port) }
                    .ifEmpty {
                        listOf(
                            InetSocketAddress.createUnresolved(
                                remoteAddress.hostName,
                                remoteAddress.port
                            )
                        )
                    }
                if (attempt == 0) {
                    PacketLogger.event(
                        "upstream dns ${remoteAddress.hostName} -> " +
                            candidates.map { it.address?.hostAddress ?: "unresolved" }
                    )
                }
                for (target in candidates) {
                    try {
                        val clientSession = attemptConnection(target, onSessionCreated)
                        PacketLogger.event("upstream connected to $target (attempt ${attempt + 1})")
                        return@withContext Result.success(clientSession)
                    } catch (e: Exception) {
                        lastException = e
                        PacketLogger.event("upstream connect attempt ${attempt + 1} to $target failed: ${e.message}")
                        if (shouldNotRetry(e)) {
                            return@withContext Result.failure(e)
                        }
                    }
                }
                if (attempt < serverConfig.maxRetryAttempts - 1) {
                    delay(serverConfig.retryDelay)
                }
            }

            Result.failure(lastException ?: Exception("Connection failed after ${serverConfig.maxRetryAttempts} attempts"))

        } finally {
            isConnecting = false
        }
    }

    private suspend fun attemptConnection(
        resolvedAddress: InetSocketAddress,
        onSessionCreated: RoseRelaySession.ClientSession.() -> Unit
    ): RoseRelaySession.ClientSession = suspendCancellableCoroutine { continuation ->

        if (eventLoopGroup == null || eventLoopGroup!!.isShuttingDown || eventLoopGroup!!.isShutdown) {
            eventLoopGroup = NioEventLoopGroup()
        }

        val bootstrap = Bootstrap()
            .group(eventLoopGroup)
            .channelFactory(RakChannelFactory.client(NioDatagramChannel::class.java))
            .option(RakChannelOption.RAK_PROTOCOL_VERSION, rakNetProtocolVersion())
            .option(RakChannelOption.RAK_GUID, ClientIdentification.generateGUID())
            .option(RakChannelOption.RAK_CONNECT_TIMEOUT, serverConfig.connectionTimeout)
            .option(RakChannelOption.RAK_SESSION_TIMEOUT, serverConfig.sessionTimeout)
            .option(RakChannelOption.RAK_COMPATIBILITY_MODE, true)
            .handler(object : BedrockChannelInitializer<RoseRelaySession.ClientSession>() {

                override fun createSession0(peer: BedrockPeer, subClientId: Int): RoseRelaySession.ClientSession {
                    return roseRelaySession.ClientSession(peer, subClientId)
                }

                override fun initSession(clientSession: RoseRelaySession.ClientSession) {
                    roseRelaySession.client = clientSession
                    if (!continuation.isCompleted) {
                        continuation.resume(clientSession) {}
                    }
                    onSessionCreated(clientSession)
                }

                override fun preInitChannel(channel: Channel) {
                    channel.attr(PacketDirection.ATTRIBUTE).set(PacketDirection.SERVER_BOUND)
                    runCatching {

                        channel.parent()?.pipeline()?.addFirst(
                            "roseDatagramLogger",
                            RakNetDatagramLogger("SERVER->RELAY", "RELAY->SERVER")
                        )
                    }
                    super.preInitChannel(channel)
                }
            })
            .remoteAddress(resolvedAddress)

        val connectFuture = bootstrap.connect()
        activeChannel = connectFuture.channel()

        val timeoutJob = CoroutineScope(Dispatchers.IO).launch {
            delay(serverConfig.connectionTimeout + 10000)
            if (!continuation.isCompleted) {
                connectFuture.cancel(true)
                continuation.resumeWithException(Exception("Connection timeout after ${serverConfig.connectionTimeout}ms"))
            }
        }

        connectFuture.addListener { future ->
            timeoutJob.cancel()
            if (!future.isSuccess && !continuation.isCompleted) {
                continuation.resumeWithException(
                    future.cause() ?: Exception("Connection failed")
                )
            }
        }

        continuation.invokeOnCancellation {
            timeoutJob.cancel()
            connectFuture.cancel(true)
        }
    }




    private fun rakNetProtocolVersion(): Int {
        return try {
            roseRelaySession.server.codec.raknetProtocolVersion
        } catch (_: Exception) {
            11
        }
    }

    private fun shouldNotRetry(exception: Exception): Boolean {
        val message = exception.message?.lowercase() ?: ""
        return message.contains("incompatible") || message.contains("already connected")
    }
}