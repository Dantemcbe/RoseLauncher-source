package com.dantekt.roselauncher.game.module.misc

import com.dantekt.roselauncher.game.InterceptablePacket
import com.dantekt.roselauncher.game.Module
import com.dantekt.roselauncher.game.ModuleCategory
import com.dantekt.roselauncher.game.inventory.ContainerInventory
import org.cloudburstmc.protocol.bedrock.data.inventory.ContainerType
import org.cloudburstmc.protocol.bedrock.data.inventory.ItemData
import org.cloudburstmc.protocol.bedrock.packet.ContainerClosePacket
import org.cloudburstmc.protocol.bedrock.packet.ContainerOpenPacket
import org.cloudburstmc.protocol.bedrock.packet.InventorySlotPacket
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket

























class ChestStealerModule : Module("chest_stealer", ModuleCategory.Misc) {

    private var cps by intValue("cps", 8, 1..20)
    private var closeMenu by boolValue("close_menu", true)

    private var lastStealAt = 0L
    private var containerOpenedAt = 0L
    private var activeContainerId = -1


    private var closeSentFor = -1

    override fun onDisabled() {
        super.onDisabled()
        reset()
    }

    override fun onDisconnect(reason: String) {
        reset()
    }

    override fun beforePacketBound(interceptablePacket: InterceptablePacket) {
        if (!isEnabled || !isSessionCreated) return
        when (val packet = interceptablePacket.packet) {
            is ContainerOpenPacket -> {
                val id = packet.id.toInt()
                if (id != 0) {
                    activeContainerId = id
                    containerOpenedAt = System.currentTimeMillis()
                    lastStealAt = 0L
                    closeSentFor = -1
                }
            }
            is ContainerClosePacket -> {
                if (packet.id.toInt() == activeContainerId) {
                    activeContainerId = -1
                }
            }
            is PlayerAuthInputPacket -> trySteal()
        }
    }

    private fun trySteal() {
        val container = session.localPlayer.openContainer as? ContainerInventory ?: return
        val now = System.currentTimeMillis()


        if (container.containerId != activeContainerId) {
            activeContainerId = container.containerId
            containerOpenedAt = now
            lastStealAt = 0L
            closeSentFor = -1
        }



        if (closeSentFor == container.containerId) return

        val content = container.content
        if (content.isEmpty()) return



        if (now - containerOpenedAt < OPEN_STEAL_DELAY_MS) return




        var containerSlot: Int? = null
        for (i in content.indices) {
            val item = content.getOrNull(i) ?: continue
            if (item.count <= 0) continue
            containerSlot = i
            break
        }

        if (containerSlot == null) {


            if (closeMenu && now - containerOpenedAt > CLOSE_GRACE_MS) {
                closeContainer(container)
            }
            return
        }

        val playerInventory = session.localPlayer.inventory
        val playerSlot = playerInventory.findEmptySlot()
        if (playerSlot == null) {

            if (closeMenu && now - containerOpenedAt > CLOSE_GRACE_MS) {
                closeContainer(container)
            }
            return
        }

        val interval = 1000L / cps.coerceIn(1, 20)
        if (now - lastStealAt < interval) return

        val srcItem = container.content[containerSlot]






        val authId = if (session.localPlayer.inventoriesServerAuthoritative) {
            playerInventory.getRequestId()
        } else {
            Int.MAX_VALUE
        }
        val packet = container.moveItem(containerSlot, playerSlot, playerInventory, authId)
        runCatching {
            session.serverBound(packet)
        }.onSuccess {
            lastStealAt = now




            container.content[containerSlot] = ItemData.AIR
            playerInventory.content[playerSlot] = srcItem


            session.clientBound(InventorySlotPacket().also {
                it.containerId = container.containerId
                it.slot = containerSlot
                it.item = ItemData.AIR
            })
            val (netContainer, netSlot) = playerInventory.getNetworkSlotInfo(playerSlot)
            session.clientBound(InventorySlotPacket().also {
                it.containerId = netContainer
                it.slot = netSlot
                it.item = srcItem
            })
        }
    }

    private fun closeContainer(container: ContainerInventory) {
        val containerId = container.containerId
        closeSentFor = containerId
        activeContainerId = -1
        runCatching {

            session.serverBound(ContainerClosePacket().apply {
                id = containerId.toByte()
                setServerInitiated(false)
                type = ContainerType.NONE
            })






            session.clientBound(ContainerClosePacket().apply {
                id = containerId.toByte()
                setServerInitiated(true)
                type = container.type
            })
        }
    }

    private fun reset() {
        lastStealAt = 0L
        containerOpenedAt = 0L
        activeContainerId = -1
        closeSentFor = -1
    }

    private companion object {

        const val OPEN_STEAL_DELAY_MS = 200L

        const val CLOSE_GRACE_MS = 500L
    }
}
