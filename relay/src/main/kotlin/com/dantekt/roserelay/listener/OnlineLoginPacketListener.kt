package com.dantekt.roserelay.listener

import com.dantekt.roserelay.RoseRelaySession
import com.dantekt.roserelay.logger.PacketLogger
import com.dantekt.roserelay.util.AuthUtils
import com.dantekt.roserelay.util.refresh
import net.raphimc.minecraftauth.bedrock.BedrockAuthManager
import org.cloudburstmc.protocol.bedrock.data.PacketCompressionAlgorithm
import org.cloudburstmc.protocol.bedrock.data.auth.AuthPayload
import org.cloudburstmc.protocol.bedrock.data.auth.AuthType
import org.cloudburstmc.protocol.bedrock.data.auth.CertificateChainPayload
import org.cloudburstmc.protocol.bedrock.data.auth.TokenPayload
import org.cloudburstmc.protocol.bedrock.packet.*
import org.cloudburstmc.protocol.bedrock.util.EncryptionUtils
import org.cloudburstmc.protocol.bedrock.util.JsonUtils
import org.jose4j.json.JsonUtil
import org.jose4j.json.internal.json_simple.JSONObject
import org.jose4j.jws.JsonWebSignature
import kotlin.io.encoding.ExperimentalEncodingApi

@Suppress("MemberVisibilityCanBePrivate")
class OnlineLoginPacketListener(
    val roseRelaySession: RoseRelaySession,
    private var authManager: BedrockAuthManager
) : RoseRelayPacketListener {

    private var skinData: JSONObject? = null
    private var clientToken: String? = null

    override fun beforeClientBound(packet: BedrockPacket): Boolean {
        if (packet is ClientToServerHandshakePacket) {



            return true
        }
        if (packet is LoginPacket) {
            val certChain = authManager.minecraftCertificateChain
            if (certChain.hasValue() && certChain.cached.isExpired) {
                try {
                    authManager = authManager.refresh()
                } catch (e: Exception) {
                    e.printStackTrace()


                    PacketLogger.event("session refresh failed: ${e.message}")
                    runCatching { roseRelaySession.roseRelay.connectionManager?.cleanup() }
                    return true
                }
            }

            try {
                val jws = JsonWebSignature()
                jws.compactSerialization = packet.clientJwt
                skinData = JSONObject(JsonUtil.parseJson(jws.unverifiedPayload))
                clientToken = (packet.authPayload as? TokenPayload)
                    ?.takeIf { it.authType == AuthType.FULL }
                    ?.token
                PacketLogger.event("client LoginPacket protocol=${packet.protocolVersion} auth=${describeAuth(packet)}")
                PacketLogger.event("client skin ${AuthUtils.skinSummary(packet.clientJwt)}")
                completeDownstreamHandshake(packet)
                connectServer()
            } catch (e: Exception) {
                e.printStackTrace()
                PacketLogger.event("login failed: ${e.message}")
                runCatching { roseRelaySession.roseRelay.connectionManager?.cleanup() }
                return true
            }
            return true
        }
        return false
    }

    @OptIn(ExperimentalEncodingApi::class)
    override fun beforeServerBound(packet: BedrockPacket): Boolean {
        if (packet is NetworkSettingsPacket) {
            PacketLogger.event("upstream NetworkSettings threshold=${packet.compressionThreshold} algo=${packet.compressionAlgorithm}")
            val threshold = packet.compressionThreshold
            if (threshold > 0) {
                roseRelaySession.client!!.setCompression(packet.compressionAlgorithm)
            } else {
                roseRelaySession.client!!.setCompression(PacketCompressionAlgorithm.NONE)
            }

            try {
                val auth = AuthUtils.fetchLoginAuth(authManager)
                logAccountMismatch(auth)
                val skinData = AuthUtils.fetchOnlineSkinData(
                    authManager,
                    skinData!!,
                    roseRelaySession.roseRelay.remoteAddress!!
                )

                val loginPacket = LoginPacket()
                loginPacket.protocolVersion = roseRelaySession.server.codec.protocolVersion
                loginPacket.authPayload = auth
                loginPacket.clientJwt = skinData
                roseRelaySession.serverBoundImmediately(loginPacket)
                PacketLogger.event("upstream LoginPacket sent protocol=${loginPacket.protocolVersion} auth=${describeAuth(loginPacket)}")
                PacketLogger.event("upstream skin ${AuthUtils.skinSummary(skinData)}")
            } catch (e: Throwable) {
                e.printStackTrace()
                PacketLogger.event("upstream auth failed: ${e.message}")

                runCatching { roseRelaySession.roseRelay.connectionManager?.cleanup() }
                return true
            }

            return true
        }
        if (packet is ServerToClientHandshakePacket) {
            try {
                val parts = packet.jwt.split(".")
                if (parts.size != 3) throw Exception("Invalid JWT format")

                val headerJson = String(java.util.Base64.getUrlDecoder().decode(parts[0]))
                val payloadJson = String(java.util.Base64.getUrlDecoder().decode(parts[1]))

                val header = JSONObject(JsonUtil.parseJson(headerJson))
                val payload = JSONObject(JsonUtil.parseJson(payloadJson))

                val x5u = header.get("x5u") as? String ?: throw Exception("Missing x5u in header")
                val serverKey = EncryptionUtils.parseKey(x5u)

                val saltString = payload.get("salt") as? String ?: throw Exception("Missing salt in payload")
                val salt = java.util.Base64.getDecoder().decode(saltString)

                val key = EncryptionUtils.getSecretKey(
                    authManager.sessionKeyPair.private,
                    serverKey,
                    salt
                )

                roseRelaySession.client!!.enableEncryption(key)
                roseRelaySession.serverBoundImmediately(ClientToServerHandshakePacket())
                PacketLogger.event("upstream encryption enabled, handshake sent")
            } catch (e: Exception) {
                e.printStackTrace()
                PacketLogger.event("upstream handshake failed: ${e.message}")
                runCatching { roseRelaySession.roseRelay.connectionManager?.cleanup() }
                return true
            }
            return true
        }
        return false
    }

    private fun connectServer() {
        try {
            roseRelaySession.roseRelay.connectToServer {
                try {
                    val packet = RequestNetworkSettingsPacket()
                    packet.protocolVersion = roseRelaySession.server.codec.protocolVersion
                    roseRelaySession.serverBoundImmediately(packet)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            PacketLogger.event("connect to server failed: ${e.message}")
            runCatching { roseRelaySession.roseRelay.connectionManager?.cleanup() }
        }
    }















    private fun completeDownstreamHandshake(packet: LoginPacket) {
        val clientPubB64 = downstreamClientKey(packet) ?: return
        try {
            val clientKey = EncryptionUtils.parseKey(clientPubB64)
            val relayKeyPair = EncryptionUtils.createKeyPair()
            val token = EncryptionUtils.generateRandomToken()
            val jwt = EncryptionUtils.createHandshakeJwt(relayKeyPair, token)
            roseRelaySession.clientBoundImmediately(
                ServerToClientHandshakePacket().apply { this.jwt = jwt }
            )
            val secret = EncryptionUtils.getSecretKey(relayKeyPair.private, clientKey, token)
            roseRelaySession.server.enableEncryption(secret)
            println("Downstream encryption enabled (online login)")
            PacketLogger.event("downstream encryption enabled (online login)")
        } catch (e: Exception) {
            e.printStackTrace()
            throw e
        }
    }

    private fun downstreamClientKey(packet: LoginPacket): String? {

        val chainPayload = packet.authPayload as? CertificateChainPayload
        if (chainPayload != null) {
            if (chainPayload.authType == AuthType.SELF_SIGNED) return null
            if (chainPayload.chain.isEmpty()) return null
            return runCatching {
                JsonWebSignature()
                    .apply { compactSerialization = chainPayload.chain[0] }
                    .getHeader("x5u") as? String
            }.getOrNull() ?: throw IllegalStateException("Login chain[0] misses x5u client key")
        }

        if (packet.authPayload is TokenPayload) {
            return runCatching {
                JsonWebSignature()
                    .apply { compactSerialization = packet.clientJwt }
                    .getHeader("x5u") as? String
            }.getOrNull() ?: throw IllegalStateException("clientJwt misses x5u client key")
        }
        return null
    }

    private fun describeAuth(packet: LoginPacket): String {
        return when (val payload = packet.authPayload) {
            is CertificateChainPayload -> "chain(${payload.chain.size}):${payload.authType}"
            is TokenPayload -> "token:${payload.authType}"
            else -> payload?.javaClass?.simpleName ?: "null"
        }
    }








    private fun logAccountMismatch(upstreamAuth: AuthPayload) {
        try {
            val downstreamToken = clientToken ?: return
            val upstreamToken = (upstreamAuth as? TokenPayload)?.token ?: return
            val clientXuid = AuthUtils.jwtXuid(downstreamToken) ?: return
            val upstreamXuid = AuthUtils.jwtXuid(upstreamToken) ?: return
            if (clientXuid != upstreamXuid) {
                PacketLogger.event("account note: game xuid=$clientXuid vs relay xuid=$upstreamXuid, upstream plays as relay account")
            }
        } catch (_: Exception) {
        }
    }
}
