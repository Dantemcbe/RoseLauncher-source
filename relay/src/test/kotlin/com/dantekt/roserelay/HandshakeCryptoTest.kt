package com.dantekt.roserelay

import com.dantekt.roserelay.util.AuthUtils
import org.cloudburstmc.protocol.bedrock.util.EncryptionUtils
import org.jose4j.json.JsonUtil
import org.jose4j.json.internal.json_simple.JSONObject
import org.jose4j.jws.JsonWebSignature
import org.jose4j.jwt.JwtClaims
import org.jose4j.jwx.HeaderParameterNames
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.Base64









class HandshakeCryptoTest {

    @Test
    fun test_downstream_handshake_key_agreement() {

        val relayKeyPair = EncryptionUtils.createKeyPair()
        val token = EncryptionUtils.generateRandomToken()
        val jwt = EncryptionUtils.createHandshakeJwt(relayKeyPair, token)


        val parts = jwt.split(".")
        assertEquals(3, parts.size, "handshake JWT must have 3 parts")
        val header = JSONObject(JsonUtil.parseJson(String(Base64.getUrlDecoder().decode(parts[0]))))
        val payload = JSONObject(JsonUtil.parseJson(String(Base64.getUrlDecoder().decode(parts[1]))))
        val relayPubB64 = header["x5u"] as String
        val salt: ByteArray = Base64.getDecoder().decode(payload["salt"] as String)
        assertArrayEquals(token, salt, "salt in JWT must match generated token")


        val clientKeyPair = EncryptionUtils.createKeyPair()
        val relayKey = EncryptionUtils.parseKey(relayPubB64)
        val clientSecret = EncryptionUtils.getSecretKey(clientKeyPair.private, relayKey, salt)


        val clientPubB64 = Base64.getEncoder().encodeToString(clientKeyPair.public.encoded)
        val clientPub = EncryptionUtils.parseKey(clientPubB64)
        val relaySecret = EncryptionUtils.getSecretKey(relayKeyPair.private, clientPub, token)

        assertArrayEquals(
            clientSecret.encoded, relaySecret.encoded,
            "both legs must derive the identical AES secret"
        )
        assertEquals("AES", relaySecret.algorithm)
        println("[crypto] handshake key agreement OK, keyLen=${relaySecret.encoded.size}")
    }

    @Test
    fun test_login_chain_x5u_extraction() {


        val clientKeyPair = EncryptionUtils.createKeyPair()
        val clientPubB64 = Base64.getEncoder().encodeToString(clientKeyPair.public.encoded)
        val chain = List(3) { selfSignedJwt(clientKeyPair, clientPubB64) }

        val first = JsonWebSignature()
        first.compactSerialization = chain[0]
        val extracted = first.getHeader("x5u") as String
        assertEquals(clientPubB64, extracted, "x5u of chain[0] must carry the client public key")

        val parsed = EncryptionUtils.parseKey(extracted)
        assertEquals(clientKeyPair.public, parsed)
        println("[crypto] chain x5u extraction OK")
    }

    @Test
    fun test_jwt_xuid_extraction() {


        val keyPair = EncryptionUtils.createKeyPair()
        val pubB64 = Base64.getEncoder().encodeToString(keyPair.public.encoded)
        val claims = JwtClaims()
        claims.setClaim("xuid", "2535407891234567")
        claims.setExpirationTimeMinutesInTheFuture(60f)
        val jws = JsonWebSignature()
        jws.payload = claims.toJson()
        jws.key = keyPair.private
        jws.algorithmHeaderValue = "ES384"
        jws.setHeader(HeaderParameterNames.X509_URL, pubB64)
        assertEquals("2535407891234567", AuthUtils.jwtXuid(jws.compactSerialization))
        assertEquals(null, AuthUtils.jwtXuid("not.a.jwt"))
        println("[crypto] xuid extraction OK")
    }

    private fun selfSignedJwt(keyPair: java.security.KeyPair, pubB64: String): String {
        val claims = JwtClaims()
        claims.setClaim("certificateAuthority", true)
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
}
