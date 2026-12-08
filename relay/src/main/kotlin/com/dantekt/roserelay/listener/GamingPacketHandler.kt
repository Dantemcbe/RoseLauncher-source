package com.dantekt.roserelay.listener

import com.dantekt.roserelay.RoseRelaySession
import com.dantekt.roserelay.definition.Definitions
import org.cloudburstmc.protocol.bedrock.data.definitions.SimpleNamedDefinition
import org.cloudburstmc.protocol.bedrock.packet.BedrockPacket
import org.cloudburstmc.protocol.bedrock.packet.CameraPresetsPacket
import org.cloudburstmc.protocol.bedrock.packet.ItemComponentPacket
import org.cloudburstmc.protocol.bedrock.packet.StartGamePacket
import org.cloudburstmc.protocol.common.NamedDefinition
import org.cloudburstmc.protocol.common.SimpleDefinitionRegistry

@Suppress("MemberVisibilityCanBePrivate")
class GamingPacketHandler(
    val roseRelaySession: RoseRelaySession
) : RoseRelayPacketListener {

    override fun beforeClientBound(packet: BedrockPacket): Boolean {
        return false
    }

    override fun beforeServerBound(packet: BedrockPacket): Boolean {
        if (packet is StartGamePacket) {
            try {
                Definitions.setStartGameItems(packet.itemDefinitions)

                roseRelaySession.client?.peer?.codecHelper?.itemDefinitions = Definitions.itemDefinitions
                roseRelaySession.server.peer.codecHelper.itemDefinitions = Definitions.itemDefinitions

                if (packet.isBlockNetworkIdsHashed) {
                    roseRelaySession.client?.peer?.codecHelper?.blockDefinitions = Definitions.blockDefinitionsHashed
                    roseRelaySession.server.peer.codecHelper.blockDefinitions = Definitions.blockDefinitionsHashed
                } else {
                    roseRelaySession.client?.peer?.codecHelper?.blockDefinitions = Definitions.blockDefinitions
                    roseRelaySession.server.peer.codecHelper.blockDefinitions = Definitions.blockDefinitions
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        if (packet is ItemComponentPacket) {
            try {



                Definitions.addItemComponentItems(packet.items)

                roseRelaySession.client?.peer?.codecHelper?.itemDefinitions = Definitions.itemDefinitions
                roseRelaySession.server.peer.codecHelper.itemDefinitions = Definitions.itemDefinitions
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        if (packet is CameraPresetsPacket) {
            try {
                val cameraDefinitions = SimpleDefinitionRegistry.builder<NamedDefinition>()
                    .addAll(List(packet.presets.size) {
                        SimpleNamedDefinition(packet.presets[it].identifier, it)
                    })
                    .build()

                roseRelaySession.client!!.peer.codecHelper.cameraPresetDefinitions = cameraDefinitions
                roseRelaySession.server.peer.codecHelper.cameraPresetDefinitions = cameraDefinitions
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return false
    }
}