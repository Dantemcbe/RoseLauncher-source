package com.dantekt.roserelay

import com.dantekt.roserelay.codec.CodecRegistry
import io.netty.buffer.Unpooled
import org.cloudburstmc.protocol.bedrock.codec.v729.serializer.InventoryContentSerializer_v729
import org.cloudburstmc.protocol.bedrock.codec.v729.serializer.InventorySlotSerializer_v729
import org.cloudburstmc.protocol.bedrock.data.EncodingSettings
import org.cloudburstmc.protocol.bedrock.data.definitions.ItemDefinition
import org.cloudburstmc.protocol.bedrock.data.definitions.SimpleItemDefinition
import org.cloudburstmc.protocol.bedrock.data.inventory.ContainerSlotType
import org.cloudburstmc.protocol.bedrock.data.inventory.FullContainerName
import org.cloudburstmc.protocol.bedrock.data.inventory.ItemData
import org.cloudburstmc.protocol.bedrock.packet.InventoryContentPacket
import org.cloudburstmc.protocol.bedrock.packet.InventorySlotPacket
import org.cloudburstmc.protocol.common.SimpleDefinitionRegistry
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test












class InventoryFramingTest {

    private val sword = SimpleItemDefinition("minecraft:iron_sword", 309, false)

    private fun helper(protocol: Int = 2168) =
        CodecRegistry.getCodecByProtocol(protocol)!!.createHelper().apply {
            itemDefinitions = SimpleDefinitionRegistry.builder<ItemDefinition>()
                .add(ItemDefinition.AIR)
                .add(sword)
                .build()
            blockDefinitions = SimpleDefinitionRegistry.builder<org.cloudburstmc.protocol.bedrock.data.definitions.BlockDefinition>()
                .build()
            encodingSettings = EncodingSettings.UNLIMITED
        }

    private fun patched2168() = CodecRegistry.getCodecByProtocol(2168)!!.toBuilder()
        .updateSerializer(InventoryContentPacket::class.java, InventoryContentSerializer_v729.INSTANCE)
        .updateSerializer(InventorySlotPacket::class.java, InventorySlotSerializer_v729.INSTANCE)
        .build()

    private fun swordStack(netId: Int = 1) = ItemData.builder()
        .definition(sword)
        .damage(0)
        .count(1)
        .tag(null)
        .canPlace(*arrayOf<String>())
        .canBreak(*arrayOf<String>())
        .blockingTicks(0)
        .blockDefinition(null)
        .usingNetId(true)
        .netId(netId)
        .build()

    @Test
    fun `real Hive slot bytes decode correctly only with native codec`() {



        val raw = byteArrayOf(
            0x00, 0x00, 0x00, 0x00, 0x35, 0x01, 0x01, 0x00,
            0x00, 0x01, 0x02, 0x00, 0x0a,
            0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00
        )
        val native = CodecRegistry.getCodecByProtocol(2168)!!
        val slotId = native.getPacketDefinition(InventorySlotPacket::class.java).id

        val buf = Unpooled.wrappedBuffer(raw)
        try {
            val decoded = native.tryDecode(helper(), buf, slotId) as InventorySlotPacket
            println("NATIVE DECODED: container=${decoded.containerId} slot=${decoded.slot} def=${decoded.item.definition} damage=${decoded.item.damage} count=${decoded.item.count} netId=${decoded.item.netId} usingNet=${decoded.item.isUsingNetId} containerName=${decoded.containerNameData} storage=${decoded.storageItem}")
            assertEquals(0, decoded.containerId)
            assertEquals(0, decoded.slot)
            assertNotNull(decoded.item.definition)
            assertEquals(309, decoded.item.definition.runtimeId)
            assertEquals("minecraft:iron_sword", decoded.item.definition.identifier)
            assertEquals(1, decoded.item.count)


            assertEquals(1, decoded.item.netId)
            println("native 2168 slot decode OK: ${decoded.item.definition.identifier} x${decoded.item.count}")
        } finally {
            buf.release()
        }


        val patched = patched2168()
        val buf2 = Unpooled.wrappedBuffer(raw)
        try {
            val broken = try {
                patched.tryDecode(helper(), buf2, slotId) as InventorySlotPacket
            } catch (e: Exception) {
                println("patched v729 slot decode threw as expected: ${e.message}")
                null
            }
            if (broken != null) {

                assertTrue(
                    broken.item.definition == null || broken.item.definition.runtimeId != 309,
                    "v729 downgrade unexpectedly decoded the item correctly"
                )
                println("patched v729 slot decode garbage: definition=${broken.item.definition} container=${broken.containerNameData} size=${broken.dynamicContainerSize}")
            }
        } finally {
            buf2.release()
        }
    }

    @Test
    fun `native 2168 round-trips slot and content with container data`() {
        val native = CodecRegistry.getCodecByProtocol(2168)!!
        val h = helper()
        val slotId = native.getPacketDefinition(InventorySlotPacket::class.java).id
        val contentId = native.getPacketDefinition(InventoryContentPacket::class.java).id

        val slot = InventorySlotPacket().apply {
            containerId = 0
            slot = 5
            containerNameData = FullContainerName(ContainerSlotType.INVENTORY, 0)
            storageItem = ItemData.AIR
            item = swordStack()
        }
        val buf = Unpooled.buffer()
        try {
            native.tryEncode(h, buf, slot)
            val decoded = native.tryDecode(h, buf, slotId) as InventorySlotPacket
            assertEquals(309, decoded.item.definition.runtimeId)
            assertEquals(1, decoded.item.count)
            assertEquals(1, decoded.item.netId)
            assertEquals(ContainerSlotType.INVENTORY, decoded.containerNameData.container)
        } finally {
            buf.release()
        }

        val content = InventoryContentPacket().apply {
            containerId = 0
            contents = arrayListOf(swordStack())
            containerNameData = FullContainerName(ContainerSlotType.INVENTORY, 0)
            storageItem = ItemData.AIR
        }
        val buf2 = Unpooled.buffer()
        try {
            native.tryEncode(h, buf2, content)
            val decoded = native.tryDecode(h, buf2, contentId) as InventoryContentPacket
            assertEquals(1, decoded.contents.size)
            assertEquals(309, decoded.contents[0].definition.runtimeId)
            assertNotNull(decoded.containerNameData)
            assertNotNull(decoded.storageItem)
        } finally {
            buf2.release()
        }
    }
}
