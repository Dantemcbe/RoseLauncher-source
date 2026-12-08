package com.dantekt.roserelay

import com.dantekt.roserelay.codec.CodecRegistry
import io.netty.buffer.Unpooled
import org.cloudburstmc.protocol.bedrock.codec.v1001.Bedrock_v1001
import org.cloudburstmc.protocol.bedrock.codec.v975.Bedrock_v975
import org.cloudburstmc.protocol.bedrock.data.EncodingSettings
import org.cloudburstmc.protocol.bedrock.data.definitions.ItemDefinition
import org.cloudburstmc.protocol.bedrock.data.definitions.SimpleItemDefinition
import org.cloudburstmc.protocol.bedrock.data.inventory.ContainerSlotType
import org.cloudburstmc.protocol.bedrock.data.inventory.FullContainerName
import org.cloudburstmc.protocol.bedrock.data.inventory.ItemData
import org.cloudburstmc.protocol.bedrock.packet.*
import org.cloudburstmc.protocol.common.SimpleDefinitionRegistry
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class Codec975_1001VerifyTest {

    @Test
    fun `v975 and v1001 codecs have correct protocol and game version`() {
        assertEquals(975, Bedrock_v975.CODEC.protocolVersion)
        assertEquals("1.26.20", Bedrock_v975.CODEC.minecraftVersion)
        assertEquals(1001, Bedrock_v1001.CODEC.protocolVersion)
        assertEquals("1.26.30", Bedrock_v1001.CODEC.minecraftVersion)
    }

    @Test
    fun `registry resolves 975 and 1001 exactly`() {
        assertSame(Bedrock_v975.CODEC, CodecRegistry.getCodecByProtocol(975))
        assertSame(Bedrock_v1001.CODEC, CodecRegistry.getCodecByProtocol(1001))
        assertEquals("1.26.20", CodecRegistry.getMinecraftVersion(975))
        assertEquals("1.26.30", CodecRegistry.getMinecraftVersion(1001))
    }

    @Test
    fun `v975 and v1001 packet tables are complete`() {
        for ((codec, proto) in listOf(Bedrock_v975.CODEC to 975, Bedrock_v1001.CODEC to 1001)) {
            var count = 0
            for (id in 0..400) {
                val definition = try {
                    codec.getPacketDefinition(id)
                } catch (_: Exception) {
                    null
                } ?: continue
                assertNotNull(definition.factory.get(), "No factory for packet id=$id on $proto")
                assertNotNull(definition.serializer, "No serializer for packet id=$id on $proto")
                count++
            }
            println("$proto registered packets verified: $count")
            assertTrue(count > 200, "Expected 200+ packets for $proto, got $count")


            for (packetClass in listOf(
                StartGamePacket::class.java,
                LoginPacket::class.java,
                TransferPacket::class.java,
                InventoryContentPacket::class.java,
                InventorySlotPacket::class.java,
                PlayerListPacket::class.java,
                ItemComponentPacket::class.java,
                ItemStackRequestPacket::class.java,
                ItemStackResponsePacket::class.java,
                DisconnectPacket::class.java
            )) {
                assertNotNull(codec.getPacketDefinition(packetClass), "$packetClass missing on $proto")
            }
        }

        assertNotNull(Bedrock_v975.CODEC.getPacketDefinition(ServerStoreInfoPacket::class.java))
        assertNotNull(Bedrock_v1001.CODEC.getPacketDefinition(ClientboundUpdateSoundDataPacket::class.java))
        assertEquals(346, Bedrock_v975.CODEC.getPacketDefinition(ServerStoreInfoPacket::class.java).id)
        assertEquals(348, Bedrock_v1001.CODEC.getPacketDefinition(ClientboundUpdateSoundDataPacket::class.java).id)
    }

    @Test
    fun `v975 and v1001 round-trip transfer and inventory slot natively`() {
        val sword = SimpleItemDefinition("minecraft:iron_sword", 309, false)
        for ((codec, proto) in listOf(Bedrock_v975.CODEC to 975, Bedrock_v1001.CODEC to 1001)) {
            val helper = codec.createHelper().apply {
                itemDefinitions = SimpleDefinitionRegistry.builder<ItemDefinition>()
                    .add(ItemDefinition.AIR)
                    .add(sword)
                    .build()
                blockDefinitions = SimpleDefinitionRegistry.builder<org.cloudburstmc.protocol.bedrock.data.definitions.BlockDefinition>()
                    .build()
                encodingSettings = EncodingSettings.UNLIMITED
            }

            val transferDef = codec.getPacketDefinition(TransferPacket::class.java)
            val transfer = TransferPacket().apply {
                address = "127.0.0.1"
                port = 19132
            }
            val buf = Unpooled.buffer()
            try {
                codec.tryEncode(helper, buf, transfer)
                val decoded = codec.tryDecode(helper, buf, transferDef.id) as TransferPacket
                assertEquals("127.0.0.1", decoded.address)
                assertEquals(19132, decoded.port)
            } finally {
                buf.release()
            }



            val slotDef = codec.getPacketDefinition(InventorySlotPacket::class.java)
            val slot = InventorySlotPacket().apply {
                containerId = 0
                slot = 5
                containerNameData = FullContainerName(ContainerSlotType.INVENTORY, 0)
                storageItem = ItemData.AIR
                item = ItemData.builder()
                    .definition(sword)
                    .damage(0)
                    .count(1)
                    .tag(null)
                    .canPlace(*arrayOf<String>())
                    .canBreak(*arrayOf<String>())
                    .blockingTicks(0)
                    .blockDefinition(null)
                    .usingNetId(true)
                    .netId(1)
                    .build()
            }
            val buf2 = Unpooled.buffer()
            try {
                codec.tryEncode(helper, buf2, slot)
                val decoded = codec.tryDecode(helper, buf2, slotDef.id) as InventorySlotPacket
                assertEquals(309, decoded.item.definition.runtimeId)
                assertEquals(1, decoded.item.count)
                assertEquals(ContainerSlotType.INVENTORY, decoded.containerNameData.container)
                println("$proto native slot round-trip OK")
            } finally {
                buf2.release()
            }
        }
    }
}
