package com.dantekt.roselauncher.game

import android.util.Log
import com.dantekt.roselauncher.application.AppContext
import com.dantekt.roselauncher.game.entity.LocalPlayer
import com.dantekt.roselauncher.game.registry.BlockMapping
import com.dantekt.roselauncher.game.registry.BlockMappingProvider
import com.dantekt.roselauncher.game.registry.ItemMapping
import com.dantekt.roselauncher.game.registry.ItemMappingProvider
import com.dantekt.roselauncher.game.world.Level
import com.dantekt.roserelay.RoseRelaySession
import com.dantekt.roserelay.definition.Definitions
import com.dantekt.roserelay.logger.PacketLogger
import org.cloudburstmc.protocol.bedrock.packet.BedrockPacket
import org.cloudburstmc.protocol.bedrock.packet.DisconnectPacket
import org.cloudburstmc.protocol.bedrock.packet.ItemComponentPacket
import org.cloudburstmc.protocol.bedrock.packet.PlayStatusPacket
import org.cloudburstmc.protocol.bedrock.packet.StartGamePacket
import org.cloudburstmc.protocol.bedrock.packet.TextPacket
import org.cloudburstmc.protocol.bedrock.packet.TransferPacket
import org.cloudburstmc.protocol.bedrock.packet.UnknownPacket

@Suppress("MemberVisibilityCanBePrivate")
class GameSession(val roseRelaySession: RoseRelaySession) : ComposedPacketHandler {

    val localPlayer = LocalPlayer(this)
    val level = Level(this)

    val protocolVersion: Int
        get() = roseRelaySession.server.codec.protocolVersion

    private val mappingProviderContext = AppContext.instance

    private val blockMappingProvider = BlockMappingProvider(mappingProviderContext)
    private val itemMappingProvider = ItemMappingProvider(mappingProviderContext)

    lateinit var blockMapping: BlockMapping
    lateinit var itemMapping: ItemMapping

    private var startGameReceived = false
    private var basePaletteProtocol = -1
    private var blockPaletteProtocol = -1

    fun clientBound(packet: BedrockPacket) {
        roseRelaySession.clientBound(packet)
    }

    fun serverBound(packet: BedrockPacket) {
        roseRelaySession.serverBound(packet)
    }

    override fun beforeClientBound(packet: BedrockPacket): Boolean {
        if (packet is UnknownPacket) {


            PacketLogger.event("raw-fwd C->S id=0x${packet.packetId.toString(16)} len=${packet.payload?.readableBytes() ?: -1}")
        }
        return beforePacketBound(packet)
    }

    override fun beforeServerBound(packet: BedrockPacket): Boolean {
        if (packet is UnknownPacket) {
            PacketLogger.event("raw-fwd S->C id=0x${packet.packetId.toString(16)} len=${packet.payload?.readableBytes() ?: -1}")
        }
        return beforePacketBound(packet)
    }

    override fun beforePacketBound(packet: BedrockPacket): Boolean {
        when (packet) {
            is StartGamePacket -> {
                PacketLogger.event("StartGame world=${packet.levelName} entityId=${packet.runtimeEntityId} gamemode=${packet.playerGameType}")
                try {





                    if (basePaletteProtocol != protocolVersion) {
                        try {
                            val base = itemMappingProvider.craftMapping(protocolVersion)
                            Definitions.setBasePalette(base.snapshot())
                            basePaletteProtocol = protocolVersion
                            Log.i("GameSession", "Seeded base item palette for protocol $protocolVersion")
                        } catch (e: Exception) {
                            Log.w("GameSession", "No local base palette for protocol $protocolVersion, server-only", e)
                        }
                    }


                    val registry = Definitions.setStartGameItems(packet.itemDefinitions)

                    roseRelaySession.server.peer.codecHelper.itemDefinitions = registry
                    roseRelaySession.client?.peer?.codecHelper?.itemDefinitions = registry
                    itemMapping = ItemMapping.fromDefinitions(Definitions.snapshotEffectiveItems())

                    Log.i("GameSession", "Successfully set up codecHelper itemDefinitions: ${packet.itemDefinitions.size} server items, ${Definitions.snapshotEffectiveItems().size} effective")
                } catch (e: Exception) {
                    Log.e("GameSession", "Failed to set up codecHelper itemDefinitions", e)
                }

                if (!startGameReceived) {
                    startGameReceived = true
                    Log.i("GameSession", "StartGamePacket received")
                }

                try {







                    if (blockPaletteProtocol != protocolVersion) {
                        blockMapping = blockMappingProvider.craftMapping(protocolVersion)
                        blockPaletteProtocol = protocolVersion
                        Log.i(
                            "GameSession",
                            "Loaded block palette: ${blockMapping.size} states " +
                                "(asset v${blockMapping.assetVersion}, protocol $protocolVersion)"
                        )
                    }



                    roseRelaySession.server.peer.codecHelper.blockDefinitions = blockMapping
                    roseRelaySession.client?.peer?.codecHelper?.blockDefinitions = blockMapping
                    PacketLogger.event(
                        "BlockPalette assetV=${blockMapping.assetVersion} " +
                            "states=${blockMapping.size} hashed=${packet.isBlockNetworkIdsHashed} " +
                            "protocol=$protocolVersion"
                    )
                } catch (e: Exception) {
                    Log.e("GameSession", "Failed to load block palette for protocol $protocolVersion", e)
                }

                try {


                    if (!::itemMapping.isInitialized) {
                        itemMapping = itemMappingProvider.craftMapping(protocolVersion)
                    }

                    Log.i("GameSession", "Loaded mappings for protocol $protocolVersion")
                } catch (e: Exception) {
                    Log.e("GameSession", "Failed to load mappings for protocol $protocolVersion", e)
                }
            }

            is PlayStatusPacket -> {
                PacketLogger.event("PlayStatus ${packet.status}")
            }

            is TransferPacket -> {
                PacketLogger.event("Transfer seen ${packet.address}:${packet.port}")
            }

            is DisconnectPacket -> {
                PacketLogger.event("Disconnect kick=${packet.kickMessage}")
            }

            is ItemComponentPacket -> {
                try {





                    val registry = Definitions.addItemComponentItems(packet.items)

                    roseRelaySession.server.peer.codecHelper.itemDefinitions = registry
                    roseRelaySession.client?.peer?.codecHelper?.itemDefinitions = registry
                    itemMapping = ItemMapping.fromDefinitions(Definitions.snapshotEffectiveItems())

                    Log.i("GameSession", "Merged ItemComponentPacket: ${packet.items.size} custom items, ${Definitions.snapshotEffectiveItems().size} effective")
                } catch (e: Exception) {
                    Log.e("GameSession", "Failed to update codecHelper from ItemComponentPacket", e)
                }
            }
        }

        localPlayer.onPacketBound(packet)
        level.onPacketBound(packet)

        val interceptablePacket = InterceptablePacket(packet)

        for (module in ModuleManager.modules) {

            if (!module.isSessionCreated) {
                module.session = this
            }
            module.beforePacketBound(interceptablePacket)
            if (interceptablePacket.isIntercepted) {
                return true
            }
        }

        if (interceptablePacket.isModified) {
            roseRelaySession.markPacketModified()
        }

        return false
    }

    override fun afterPacketBound(packet: BedrockPacket) {
        for (module in ModuleManager.modules) {
            module.afterPacketBound(packet)
        }
    }

    override fun onDisconnect(reason: String) {
        localPlayer.onDisconnect()
        level.onDisconnect()
        startGameReceived = false
        basePaletteProtocol = -1
        blockPaletteProtocol = -1
        runCatching { Definitions.resetItemPalette() }

        for (module in ModuleManager.modules) {
            module.onDisconnect(reason)
        }
    }


    fun blockIdentifier(runtimeId: Int): String =
        if (::blockMapping.isInitialized) {
            blockMapping.identifier(runtimeId)
        } else {
            "runtime#$runtimeId"
        }

    fun displayClientMessage(message: String, type: TextPacket.Type = TextPacket.Type.RAW) {        val textPacket = TextPacket()
        textPacket.type = type
        textPacket.sourceName = ""
        textPacket.setMessage(message)
        textPacket.xuid = ""
        textPacket.platformChatId = ""
        textPacket.setFilteredMessage("")
        clientBound(textPacket)
    }

}