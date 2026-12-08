package com.dantekt.roserelay

import io.netty.buffer.Unpooled
import org.cloudburstmc.protocol.common.util.Zlib
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Test
import java.util.Random

class ZlibStressTest {

    private fun roundTrip(zlib: Zlib, size: Int, seed: Long) {
        val random = Random(seed)
        val input = ByteArray(size)

        val alphabet = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789{}}\":, ".toByteArray()
        for (i in input.indices) {
            input[i] = if (random.nextInt(10) == 0) random.nextInt(256).toByte() else alphabet[random.nextInt(alphabet.size)]
        }
        val uncompressed = Unpooled.wrappedBuffer(input)
        val compressed = Unpooled.buffer()
        try {
            zlib.deflate(uncompressed, compressed, 7)
            println("size=$size compressed=${compressed.readableBytes()}")
            val decompressed = zlib.inflate(compressed, 100 * 1024 * 1024)
            try {
                val output = ByteArray(decompressed.readableBytes())
                decompressed.getBytes(decompressed.readerIndex(), output)
                assertArrayEquals(input, output, "round-trip mismatch at size=$size")
            } finally {
                decompressed.release()
            }
        } finally {
            uncompressed.release()
            compressed.release()
        }
    }

    @Test
    fun `zlib default round-trips login sizes`() {
        roundTrip(Zlib.DEFAULT, 1_400, 1)
        roundTrip(Zlib.DEFAULT, 30_000, 2)
        roundTrip(Zlib.DEFAULT, 588_065, 3)
    }

    @Test
    fun `zlib raw round-trips login sizes`() {
        roundTrip(Zlib.RAW, 1_400, 4)
        roundTrip(Zlib.RAW, 30_000, 5)
        roundTrip(Zlib.RAW, 588_065, 6)
    }
}
