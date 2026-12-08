package com.dantekt.roserelay.util

import com.dantekt.roserelay.RoseRelay
import com.dantekt.roserelay.RoseRelaySession
import com.dantekt.roserelay.address.RoseAddress
import com.dantekt.roserelay.codec.CodecRegistry
import net.raphimc.minecraftauth.MinecraftAuth
import net.raphimc.minecraftauth.bedrock.BedrockAuthManager
import net.raphimc.minecraftauth.msa.model.MsaDeviceCode
import net.raphimc.minecraftauth.msa.service.impl.DeviceCodeMsaAuthService
import org.cloudburstmc.protocol.bedrock.BedrockPong
import java.io.File
import java.nio.file.Paths
import java.util.function.Consumer

fun captureGamePacket(
    advertisement: BedrockPong = RoseRelay.DefaultAdvertisement,
    localAddress: RoseAddress = RoseAddress("0.0.0.0", 19132),
    remoteAddress: RoseAddress,
    onSessionCreated: RoseRelaySession.() -> Unit
): RoseRelay {
    CodecRegistry.getLatestCodec()
    return RoseRelay(
        localAddress = localAddress,
        advertisement = advertisement
    ).capture(
        remoteAddress = remoteAddress,
        onSessionCreated = onSessionCreated
    )
}

fun authorize(
    cache: Boolean = true,
    file: File? = Paths.get(".").resolve("bedrockSession.json").toFile(),
    gameVersion: String = CodecRegistry.CURRENT_VERSION,
    msaDeviceCodeCallback: Consumer<MsaDeviceCode> = Consumer {
        println("Go to ${it.directVerificationUri}")
    }
): BedrockAuthManager {
    val httpClient = MinecraftAuth.createHttpClient()

    if (cache && file != null && file.exists()) {
        val json = com.google.gson.JsonParser.parseString(file.readText()).asJsonObject
        return BedrockAuthManager.fromJson(httpClient, gameVersion, json)
    }

    val authManager = BedrockAuthManager.create(httpClient, gameVersion)
        .login({ client, config, callback -> DeviceCodeMsaAuthService(client, config, callback) }, msaDeviceCodeCallback)

    if (cache && file != null && !file.isDirectory) {
        val json = AuthUtils.gson.toJson(BedrockAuthManager.toJson(authManager))
        file.writeText(json)
    }

    return authManager
}

fun BedrockAuthManager.refresh(): BedrockAuthManager {
    this.minecraftCertificateChain.refresh()

    runCatching { this.minecraftMultiplayerToken.refresh() }
    runCatching { this.playFabToken.refresh() }
    return this
}
