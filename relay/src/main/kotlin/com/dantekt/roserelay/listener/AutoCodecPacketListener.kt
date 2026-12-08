package com.dantekt.roserelay.listener

import com.dantekt.roserelay.RoseRelaySession
import com.dantekt.roserelay.codec.CodecRegistry
import com.dantekt.roserelay.definition.Definitions
import org.cloudburstmc.protocol.bedrock.codec.BedrockCodec
import org.cloudburstmc.protocol.bedrock.data.EncodingSettings
import org.cloudburstmc.protocol.bedrock.data.PacketCompressionAlgorithm
import org.cloudburstmc.protocol.bedrock.packet.*

@Suppress("MemberVisibilityCanBePrivate")
class AutoCodecPacketListener(
    val roseRelaySession: RoseRelaySession
) : RoseRelayPacketListener {

    companion object {
        private fun fetchCodecForProtocol(protocolVersion: Int): BedrockCodec {
            return CodecRegistry.getClosestCodec(protocolVersion)
        }
    }

    override fun beforeClientBound(packet: BedrockPacket): Boolean {
        if (packet is RequestNetworkSettingsPacket) {
            try {









                val bedrockCodec = fetchCodecForProtocol(packet.protocolVersion)

                roseRelaySession.server.codec = bedrockCodec
                roseRelaySession.server.peer.codecHelper.apply {
                    itemDefinitions = Definitions.itemDefinitions
                    blockDefinitions = Definitions.blockDefinitions
                    cameraPresetDefinitions = Definitions.cameraPresetDefinitions





                    encodingSettings = EncodingSettings.UNLIMITED
                }

                val networkSettingsPacket = NetworkSettingsPacket()
                networkSettingsPacket.compressionThreshold = 1
                networkSettingsPacket.compressionAlgorithm = PacketCompressionAlgorithm.ZLIB

                roseRelaySession.clientBoundImmediately(networkSettingsPacket)
                roseRelaySession.server.setCompression(PacketCompressionAlgorithm.ZLIB)
            } catch (e: Exception) {
                e.printStackTrace()

                return true
            }
            return true
        }
        return false
    }
}