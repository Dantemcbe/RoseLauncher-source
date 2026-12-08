package com.dantekt.roserelay

import com.dantekt.roserelay.codec.CodecRegistry
import io.netty.buffer.Unpooled
import org.cloudburstmc.protocol.bedrock.codec.BedrockCodecHelper
import org.cloudburstmc.protocol.bedrock.codec.BedrockPacketSerializer
import org.cloudburstmc.protocol.bedrock.packet.TransferPacket
import org.cloudburstmc.protocol.bedrock.packet.UnknownPacket
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test








class DecodeFailureFallbackTest {

    @Test
    fun `decoder Error falls back to raw UnknownPacket with intact payload`() {
        val codec = CodecRegistry.getCodecByProtocol(2168)!!.toBuilder()
            .updateSerializer(TransferPacket::class.java, object : BedrockPacketSerializer<TransferPacket> {
                override fun serialize(buffer: io.netty.buffer.ByteBuf, helper: BedrockCodecHelper, packet: TransferPacket) {
                    throw UnsupportedOperationException("not needed")
                }

                override fun deserialize(buffer: io.netty.buffer.ByteBuf, helper: BedrockCodecHelper, packet: TransferPacket) {

                    throw NoClassDefFoundError("java/awt/Color")
                }
            })
            .build()
        val id = codec.getPacketDefinition(TransferPacket::class.java).id
        val raw = byteArrayOf(0x01, 0x02, 0x03, 0x04, 0x05)

        val buf = Unpooled.wrappedBuffer(raw)
        try {
            val decoded = codec.tryDecode(codec.createHelper(), buf, id)
            assertTrue(decoded is UnknownPacket, "expected raw fallback, got $decoded")
            val fallback = decoded as UnknownPacket
            assertEquals(id, fallback.packetId)
            val out = ByteArray(fallback.payload.readableBytes())
            fallback.payload.getBytes(fallback.payload.readerIndex(), out)
            assertArrayEquals(raw, out)
            println("decode Error -> raw UnknownPacket fallback OK (id=$id, ${out.size} bytes intact)")
        } finally {
            buf.release()
        }
    }
}
