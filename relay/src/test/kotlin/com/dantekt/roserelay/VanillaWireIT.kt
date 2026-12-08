package com.dantekt.roserelay

import io.netty.buffer.Unpooled
import org.cloudburstmc.netty.channel.raknet.RakConstants
import org.cloudburstmc.netty.channel.raknet.RakReliability
import org.cloudburstmc.netty.channel.raknet.packet.EncapsulatedPacket
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.net.Inet4Address











class VanillaWireIT {

    @Test
    fun test_encapsulated_reliability_byte_has_no_custom_bits() {
        assertEquals(0x60.toByte(), encodeFlags(RakReliability.RELIABLE_ORDERED, false))
        assertEquals(0x40.toByte(), encodeFlags(RakReliability.RELIABLE, false))
        assertEquals(0x00.toByte(), encodeFlags(RakReliability.UNRELIABLE, false))
        assertEquals(0x70.toByte(), encodeFlags(RakReliability.RELIABLE_ORDERED, true))
        println("[wire] reliability bytes clean")
    }

    @Test
    fun test_first_mtu_probe_matches_vanilla() {
        assertEquals(1492, RakConstants.MTU_SIZES[0])
        println("[wire] first probe MTU=${RakConstants.MTU_SIZES[0]}")
    }

    @Test
    fun test_local_address_is_ipv4() {
        assertTrue(
            RakConstants.LOCAL_ADDRESS.address is Inet4Address,
            "internal addresses must encode as IPv4, was ${RakConstants.LOCAL_ADDRESS.address}"
        )
        assertEquals("255.255.255.255", RakConstants.LOCAL_ADDRESS.address.hostAddress)
        println("[wire] local address=${RakConstants.LOCAL_ADDRESS.address.hostAddress}")
    }

    private fun encodeFlags(reliability: RakReliability, split: Boolean): Byte {
        val packet = EncapsulatedPacket.newInstance()
        val payload = Unpooled.wrappedBuffer(ByteArray(18))
        try {
            packet.buffer = payload
            packet.reliability = reliability
            packet.reliabilityIndex = 0
            packet.orderingIndex = 0
            packet.orderingChannel = 0.toShort()
            packet.isSplit = split
            if (split) {
                packet.partCount = 1
                packet.partId = 0
                packet.partIndex = 0
            }
            val parent = Unpooled.compositeBuffer()
            try {
                packet.encode(parent)
                return parent.getByte(0)
            } finally {
                parent.release()
            }
        } finally {
            packet.release()
        }
    }
}
