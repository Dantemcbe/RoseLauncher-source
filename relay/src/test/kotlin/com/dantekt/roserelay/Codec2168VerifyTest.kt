package com.dantekt.roserelay

import com.dantekt.roserelay.codec.CodecRegistry
import org.cloudburstmc.protocol.bedrock.codec.v1001.Bedrock_v1001
import org.cloudburstmc.protocol.bedrock.codec.v2168.Bedrock_v2168
import org.cloudburstmc.protocol.bedrock.codec.v975.Bedrock_v975
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class Codec2168VerifyTest {

    @Test
    fun `v2168 codec has correct protocol and game version`() {
        assertEquals(2168, Bedrock_v2168.CODEC.protocolVersion)
        assertEquals("1.26.40", Bedrock_v2168.CODEC.minecraftVersion)
    }

    @Test
    fun `intermediate codecs present`() {
        assertEquals(975, Bedrock_v975.CODEC.protocolVersion)
        assertEquals("1.26.20", Bedrock_v975.CODEC.minecraftVersion)
        assertEquals(1001, Bedrock_v1001.CODEC.protocolVersion)
        assertEquals("1.26.30", Bedrock_v1001.CODEC.minecraftVersion)
    }

    @Test
    fun `registry resolves 2168 as latest`() {
        assertEquals(2168, CodecRegistry.CURRENT_PROTOCOL)
        assertEquals("1.26.40", CodecRegistry.CURRENT_VERSION)
        val latest = CodecRegistry.getLatestCodec()
        assertEquals(2168, latest.protocolVersion)
        assertEquals("1.26.40", latest.minecraftVersion)
        assertSame(Bedrock_v2168.CODEC, CodecRegistry.getCodecByProtocol(2168))
        assertSame(Bedrock_v975.CODEC, CodecRegistry.getCodecByProtocol(975))
        assertSame(Bedrock_v1001.CODEC, CodecRegistry.getCodecByProtocol(1001))

        assertNotNull(CodecRegistry.getCodecByProtocol(944))
        assertNotNull(CodecRegistry.getCodecByProtocol(818))
    }

    @Test
    fun `v2168 codec can round-trip a packet`() {
        val codec = Bedrock_v2168.CODEC

        var count = 0
        for (id in 0..400) {
            val definition = try {
                codec.getPacketDefinition(id)
            } catch (_: Exception) {
                null
            } ?: continue
            assertNotNull(definition.factory.get(), "No factory for packet id=$id")
            assertNotNull(definition.serializer, "No serializer for packet id=$id")
            count++
        }
        println("v2168 registered packets verified: $count")
        assertTrue(count > 200, "Expected 200+ packets for 2168, got $count")

        assertNotNull(codec.getPacketDefinition(org.cloudburstmc.protocol.bedrock.packet.StartGamePacket::class.java))
        assertNotNull(codec.getPacketDefinition(org.cloudburstmc.protocol.bedrock.packet.LoginPacket::class.java))
        assertNotNull(codec.getPacketDefinition(org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket::class.java))
        assertNotNull(codec.getPacketDefinition(org.cloudburstmc.protocol.bedrock.packet.TransferPacket::class.java))
        assertNotNull(codec.getPacketDefinition(org.cloudburstmc.protocol.bedrock.packet.ResourcePacksInfoPacket::class.java))
        assertNotNull(codec.getPacketDefinition(org.cloudburstmc.protocol.bedrock.packet.DisconnectPacket::class.java))



        val helper = codec.createHelper()
        val transferDef = codec.getPacketDefinition(org.cloudburstmc.protocol.bedrock.packet.TransferPacket::class.java)
        assertNotNull(transferDef)
        val original = org.cloudburstmc.protocol.bedrock.packet.TransferPacket()
        original.address = "127.0.0.1"
        original.port = 19132
        val buf = io.netty.buffer.Unpooled.buffer()
        try {
            codec.tryEncode(helper, buf, original)
            val decoded = codec.tryDecode(helper, buf, transferDef.id)
                as org.cloudburstmc.protocol.bedrock.packet.TransferPacket
            assertEquals(original.address, decoded.address)
            assertEquals(original.port, decoded.port)
        } finally {
            buf.release()
        }
    }
}
