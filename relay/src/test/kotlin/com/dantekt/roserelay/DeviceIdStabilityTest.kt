package com.dantekt.roserelay

import com.dantekt.roserelay.address.RoseAddress
import com.dantekt.roserelay.util.AuthUtils
import net.raphimc.minecraftauth.bedrock.BedrockAuthManager
import net.raphimc.minecraftauth.bedrock.model.MinecraftCertificateChain
import net.raphimc.minecraftauth.playfab.model.PlayFabToken
import net.raphimc.minecraftauth.util.holder.Holder
import net.raphimc.minecraftauth.util.holder.IoSupplier
import org.jose4j.json.JsonUtil
import org.jose4j.json.internal.json_simple.JSONObject
import org.jose4j.jws.JsonWebSignature
import org.jose4j.jwt.JwtClaims
import org.jose4j.jwx.HeaderParameterNames
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.security.KeyPairGenerator
import java.util.Base64
import java.util.UUID






class DeviceIdStabilityTest {

    @Test
    fun test_default_device_id_is_uuid() {
        val id = AuthUtils.randomDeviceId()
        UUID.fromString(id)                       
    }

    @Test
    fun test_skin_data_uses_provider_device_id() {        val authManager = stubAuthManager()
        val previous = AuthUtils.deviceIdProvider
        AuthUtils.deviceIdProvider = { "fixed-test-device-id" }
        try {

            val first = deviceIdFromSkin(authManager, JSONObject())
            val second = deviceIdFromSkin(authManager, JSONObject())
            assertEquals("fixed-test-device-id", first)
            assertEquals(first, second, "DeviceId must be stable across logins")




            val vanilla = JSONObject()
            vanilla["DeviceId"] = "vanilla-real-device"
            vanilla["PlayFabId"] = "VANILLA_playfab"
            vanilla["ThirdPartyName"] = "VanillaName"
            assertEquals("vanilla-real-device", deviceIdFromSkin(authManager, vanilla))
            assertEquals("abcdef123456", skinField(authManager, vanilla, "PlayFabId"))
            assertEquals("TestPlayer", skinField(authManager, vanilla, "ThirdPartyName"))
        } finally {
            AuthUtils.deviceIdProvider = previous
        }
    }

    private fun deviceIdFromSkin(authManager: BedrockAuthManager, skin: JSONObject): String {
        return skinField(authManager, skin, "DeviceId")
    }

    private fun skinField(authManager: BedrockAuthManager, skin: JSONObject, field: String): String {
        val jwt = AuthUtils.fetchOnlineSkinData(authManager, skin, RoseAddress("probe.test", 19132))
        val payload = JSONObject(JsonUtil.parseJson(String(Base64.getUrlDecoder().decode(jwt.split(".")[1]))))
        return payload[field] as String
    }

    private fun stubAuthManager(): BedrockAuthManager {
        val unsafeField = sun.misc.Unsafe::class.java.getDeclaredField("theUnsafe")
        unsafeField.isAccessible = true
        val unsafe = unsafeField.get(null) as sun.misc.Unsafe
        val authManager = unsafe.allocateInstance(BedrockAuthManager::class.java) as BedrockAuthManager

        val keyPair = KeyPairGenerator.getInstance("EC").apply { initialize(384) }.genKeyPair()
        val chainHolder = Holder<MinecraftCertificateChain>(
            IoSupplier { throw java.io.IOException("test has no network") }
        )
        chainHolder.set(MinecraftCertificateChain(selfSigned("mojang"), selfSigned("TestPlayer")))
        val playFabHolder = Holder<PlayFabToken>(
            IoSupplier { throw java.io.IOException("test has no network") }
        )
        playFabHolder.set(
            PlayFabToken(System.currentTimeMillis() + 86_400_000, "entity", "entityToken", "ABCDEF123456", "ticket")
        )

        unsafe.putObject(authManager, unsafe.objectFieldOffset(
            BedrockAuthManager::class.java.getDeclaredField("minecraftCertificateChain")), chainHolder)
        unsafe.putObject(authManager, unsafe.objectFieldOffset(
            BedrockAuthManager::class.java.getDeclaredField("playFabToken")), playFabHolder)
        unsafe.putObject(authManager, unsafe.objectFieldOffset(
            BedrockAuthManager::class.java.getDeclaredField("sessionKeyPair")), keyPair)
        return authManager
    }

    private fun selfSigned(displayName: String): String {
        val keyPair = KeyPairGenerator.getInstance("EC").apply { initialize(384) }.genKeyPair()
        val pubB64 = Base64.getEncoder().encodeToString(keyPair.public.encoded)
        val extra = JSONObject()
        extra["displayName"] = displayName
        extra["identity"] = UUID.randomUUID().toString()
        extra["XUID"] = "123456789"
        extra["titleId"] = "896928775"
        val claims = JwtClaims()
        claims.setClaim("extraData", extra)
        claims.setClaim("identityPublicKey", pubB64)
        claims.setExpirationTimeMinutesInTheFuture(2 * 24 * 60f)
        claims.setNotBeforeMinutesInThePast(1f)
        val jws = JsonWebSignature()
        jws.payload = claims.toJson()
        jws.key = keyPair.private
        jws.algorithmHeaderValue = "ES384"
        jws.setHeader(HeaderParameterNames.X509_URL, pubB64)
        return jws.compactSerialization
    }
}
