package com.dantekt.roserelay.util

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.dantekt.roserelay.address.RoseAddress
import com.dantekt.roserelay.logger.PacketLogger
import net.raphimc.minecraftauth.bedrock.BedrockAuthManager
import org.cloudburstmc.protocol.bedrock.data.auth.AuthPayload
import org.cloudburstmc.protocol.bedrock.data.auth.AuthType
import org.cloudburstmc.protocol.bedrock.data.auth.CertificateChainPayload
import org.cloudburstmc.protocol.bedrock.data.auth.TokenPayload
import org.jose4j.json.JsonUtil
import org.jose4j.json.internal.json_simple.JSONObject
import org.jose4j.jws.JsonWebSignature
import org.jose4j.jwt.JwtClaims
import org.jose4j.jwt.consumer.JwtConsumerBuilder
import org.jose4j.jwx.HeaderParameterNames
import java.security.KeyFactory
import java.security.interfaces.ECPublicKey
import java.security.spec.X509EncodedKeySpec
import java.util.*
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Suppress("SpellCheckingInspection")
object AuthUtils {

    private const val MOJANG_PUBLIC_KEY =
        "MHYwEAYHKoZIzj0CAQYFK4EEACIDYgAECRXueJeTDqNRRgJi/vlRufByu/2G0i2Ebt6YMar5QX/R0DIIyrJMcUpruK4QveTfJSTp3Shlq4Gk34cD/4GUWwkv0DVuzeuB+tXija7HBxii03NHDbPAD0AKnLr2wdAp"

    private var mojangPublicKey = fetchMojangPublicKey()

    val gson: Gson = GsonBuilder()
        .setPrettyPrinting()
        .create()










    @Volatile
    var deviceIdProvider: () -> String = { randomDeviceId() }

    fun randomDeviceId(): String {
        @OptIn(ExperimentalUuidApi::class)
        return Uuid.random().toString()
    }





    fun skinSummary(jwt: String): String = runCatching {
        val parts = jwt.split(".")
        val payload = org.jose4j.json.internal.json_simple.JSONObject(
            JsonUtil.parseJson(String(java.util.Base64.getUrlDecoder().decode(parts[1])))
        )
        listOf("DeviceId", "DeviceOS", "DeviceModel", "GameVersion", "ServerAddress", "PlayFabId", "SkinId", "LanguageCode", "ThirdPartyName", "CurrentInputMode")
            .joinToString(" ") { key -> "$key=${payload[key] ?: "-"}" }
    }.getOrElse { "unparsable:${it.message}" }






















    fun fetchLoginAuth(authManager: BedrockAuthManager): AuthPayload {

        runCatching {
            val holder = authManager.minecraftMultiplayerToken
            if (holder.hasValue()) {
                val cached = holder.cached
                if (!cached.isExpired && cached.token.isNotEmpty()) return TokenPayload(cached.token, AuthType.FULL)
            }
        }

        var lastError: Exception? = null
        repeat(2) { attempt ->
            try {
                val token = authManager.minecraftMultiplayerToken.upToDate
                if (token.token.isNotEmpty()) {
                    if (attempt > 0) PacketLogger.event("upstream auth: multiplayer token recovered on retry ${attempt + 1}")
                    return TokenPayload(token.token, AuthType.FULL)
                }
                lastError = IllegalStateException("multiplayer token is empty")
            } catch (e: Exception) {
                lastError = e

                if (attempt == 0) runCatching { Thread.sleep(400) }
            }
        }

        runCatching {
            val holder = authManager.minecraftMultiplayerToken
            if (holder.hasValue()) {
                val cached = holder.cached
                if (cached.token.isNotEmpty()) {
                    PacketLogger.event("upstream auth WARNING: using stale cached multiplayer token after refresh failure (${lastError?.message}). Join may still work.")
                    return TokenPayload(cached.token, AuthType.FULL)
                }
            }
        }
        PacketLogger.event("upstream auth WARNING: multiplayer token unavailable (${rootCause(lastError)}), falling back to certificate chain (Hive and other online servers silently park chain logins: empty PlaySound, then timeout). Re-login the relay Xbox account in the launcher.")
        return CertificateChainPayload(fetchOnlineChain(authManager), AuthType.FULL)
    }






    fun warmupXboxAuth(authManager: BedrockAuthManager): String? {
        return try {


            runCatching { authManager.minecraftCertificateChain.upToDate }.exceptionOrNull()?.let {

                PacketLogger.event("auth warmup: certificate chain refresh note: ${rootCause(it)}")
            }
            try {
                val t = authManager.minecraftMultiplayerToken.upToDate
                if (t.token.isEmpty()) return "multiplayer token is empty after refresh"
            } catch (e: Exception) {
                return "multiplayer token refresh failed: ${rootCause(e)}"
            }
            runCatching { authManager.playFabToken.upToDate }.exceptionOrNull()?.let {
                PacketLogger.event("auth warmup: playfab refresh note: ${rootCause(it)}")
            }
            null
        } catch (e: Exception) {
            rootCause(e)
        }
    }

    private fun rootCause(e: Throwable?): String {
        if (e == null) return "unknown"
        var cur: Throwable? = e
        var msg = e.message ?: e.toString()

        repeat(6) {
            val cause = cur?.cause ?: return@repeat
            if (cause === cur) return@repeat
            cur = cause
            cause.message?.takeIf { it.isNotBlank() }?.let { msg = it }
        }
        val short = msg.replace(Regex("\\s+"), " ").trim()
        return if (short.length > 300) short.take(300) + "…" else short
    }





    fun jwtXuid(jwt: String): String? = runCatching {
        val parts = jwt.split(".")
        if (parts.size != 3) return@runCatching null
        val payload = JsonUtil.parseJson(String(java.util.Base64.getUrlDecoder().decode(parts[1])))
        (payload["xuid"] ?: payload["xid"])?.toString()
    }.getOrNull()

    @OptIn(ExperimentalEncodingApi::class)
    fun fetchOnlineChain(authManager: BedrockAuthManager): List<String> {
        val certChain = cachedOrFresh(
            hasValue = { authManager.minecraftCertificateChain.hasValue() },
            cached = { authManager.minecraftCertificateChain.cached },
            fresh = { authManager.minecraftCertificateChain.upToDate }
        )
        val sessionKeyPair = authManager.sessionKeyPair

        val publicBase64Key = Base64.encode(sessionKeyPair.public.encoded)
        val consumer = JwtConsumerBuilder()
            .setAllowedClockSkewInSeconds(60)
            .setVerificationKey(mojangPublicKey)
            .build()

        val mojangJws = consumer.process(certChain.mojangJwt).joseObjects[0] as JsonWebSignature

        val claimsSet = JwtClaims()
        claimsSet.setClaim("certificateAuthority", true)
        claimsSet.setClaim("identityPublicKey", mojangJws.getHeader("x5u"))
        claimsSet.setExpirationTimeMinutesInTheFuture((2 * 24 * 60).toFloat())          
        claimsSet.setNotBeforeMinutesInThePast(1f)

        val selfSignedJws = JsonWebSignature()
        selfSignedJws.payload = claimsSet.toJson()
        selfSignedJws.key = sessionKeyPair.private
        selfSignedJws.algorithmHeaderValue = "ES384"
        selfSignedJws.setHeader(HeaderParameterNames.X509_URL, publicBase64Key)

        val selfSignedJwt = selfSignedJws.compactSerialization

        return listOf(selfSignedJwt, certChain.mojangJwt, certChain.identityJwt)
    }

    @OptIn(ExperimentalEncodingApi::class, ExperimentalUuidApi::class)
    fun fetchOnlineSkinData(
        authManager: BedrockAuthManager,
        skinData: JSONObject,
        remoteAddress: RoseAddress
    ): String {

        val certChain = cachedOrFresh(
            hasValue = { authManager.minecraftCertificateChain.hasValue() },
            cached = { authManager.minecraftCertificateChain.cached },
            fresh = { authManager.minecraftCertificateChain.upToDate }
        )
        val playFabToken = cachedOrFresh(
            hasValue = { authManager.playFabToken.hasValue() },
            cached = { authManager.playFabToken.cached },
            fresh = { authManager.playFabToken.upToDate }
        )
        val sessionKeyPair = authManager.sessionKeyPair

        val publicKeyBase64 = Base64.encode(sessionKeyPair.public.encoded)

        val overridedData = HashMap<String, Any>()


        overridedData["ServerAddress"] = "${remoteAddress.hostName}:${remoteAddress.port}"



        overridedData["PlayFabId"] = playFabToken.playFabId.lowercase(Locale.ROOT)
        overridedData["ThirdPartyName"] = certChain.identityDisplayName




        if (!skinData.containsKey("DeviceId")) {
            overridedData["DeviceId"] = deviceIdProvider()
        }
        if (!skinData.containsKey("DeviceOS")) {
            overridedData["DeviceOS"] = 1
        }

        skinData.putAll(overridedData)

        val jws = JsonWebSignature()
        jws.algorithmHeaderValue = "ES384"
        jws.setHeader(HeaderParameterNames.X509_URL, publicKeyBase64)
        jws.payload = skinData.toJSONString()
        jws.key = sessionKeyPair.private

        return jws.compactSerialization
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun fetchMojangPublicKey(): ECPublicKey {
        return KeyFactory.getInstance("EC")
            .generatePublic(X509EncodedKeySpec(Base64.decode(MOJANG_PUBLIC_KEY))) as ECPublicKey
    }





    private inline fun <T : net.raphimc.minecraftauth.util.Expirable> cachedOrFresh(
        hasValue: () -> Boolean,
        cached: () -> T,
        fresh: () -> T
    ): T {
        runCatching {
            if (hasValue()) {
                val c = cached()
                if (!c.isExpired) return c
            }
        }
        return fresh()
    }

}
