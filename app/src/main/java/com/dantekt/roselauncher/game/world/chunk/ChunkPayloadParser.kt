package com.dantekt.roselauncher.game.world.chunk
























object ChunkPayloadParser {



    data class BlockStorage(
        val bitsPerBlock: Int,
        val words: IntArray,

        val palette: List<String>
    )

    data class BlockSubChunk(val storages: List<BlockStorage>)

    data class BiomeStorage(
        val bitsPerBlock: Int,
        val words: IntArray,

        val ids: List<Int>
    )

    data class ParsedChunk(
        val subchunks: List<BlockSubChunk>,
        val biomes: List<BiomeStorage>,

        val borderOffset: Int
    )

    class MalformedException(message: String) : Exception(message)



    class Reader(val data: ByteArray) {
        var offset = 0

        val remaining: Int
            get() = data.size - offset

        fun u8(): Int {
            if (offset >= data.size) throw MalformedException("EOF at $offset/${data.size}")
            return data[offset++].toInt() and 0xFF
        }

        fun bytes(n: Int): ByteArray {
            if (offset + n > data.size) throw MalformedException("EOF reading $n at $offset/${data.size}")
            val out = data.copyOfRange(offset, offset + n)
            offset += n
            return out
        }


        fun uvarint(): Int {
            var value = 0
            var shift = 0
            repeat(5) {
                val b = u8()
                value = value or ((b and 0x7F) shl shift)
                if ((b and 0x80) == 0) return value
                shift += 7
            }
            throw MalformedException("varint too long at ${offset - 5}")
        }


        fun svarint(): Int {
            val n = uvarint()
            return (n ushr 1) xor -(n and 1)
        }


        fun svarlong(): Long {
            var value = 0L
            var shift = 0
            repeat(10) {
                val b = u8().toLong()
                value = value or ((b and 0x7F) shl shift)
                if ((b and 0x80) == 0L) return (value ushr 1) xor -(value and 1L)
                shift += 7
            }
            throw MalformedException("varlong too long")
        }

        fun intLE(): Int {
            val b = bytes(4)
            return (b[0].toInt() and 0xFF) or
                ((b[1].toInt() and 0xFF) shl 8) or
                ((b[2].toInt() and 0xFF) shl 16) or
                (b[3].toInt() shl 24)
        }

        fun ascii(len: Int): String {
            return bytes(len).toString(Charsets.UTF_8)
        }

        fun varString(): String {
            val len = uvarint()
            return ascii(len)
        }
    }



    fun wordCount(bitsPerBlock: Int): Int {
        if (bitsPerBlock == 0) return 0
        if (bitsPerBlock !in setOf(1, 2, 3, 4, 5, 6, 8, 16)) {
            throw MalformedException("bad bpb=$bitsPerBlock")
        }
        val perWord = 32 / bitsPerBlock
        return (4096 + perWord - 1) / perWord
    }








    fun parseLevelChunk(data: ByteArray, subChunkCount: Int): ParsedChunk {
        val r = Reader(data)
        val subs = ArrayList<BlockSubChunk>(subChunkCount)
        repeat(subChunkCount) {
            subs.add(parseSubChunk(r))
        }
        val biomes = ArrayList<BiomeStorage>()
        while (r.remaining > 0) {
            val h = data[r.offset].toInt() and 0xFF




            if (h == 0x00 || h == 0x01 || h >= 0x40 || (h shr 1) !in VALID_BPB) break
            biomes.add(parseBiomeStorage(r))
            if (biomes.size > 64) throw MalformedException("biome runaway")
        }
        return ParsedChunk(subs, biomes, r.offset)
    }

    private val VALID_BPB = setOf(0, 1, 2, 3, 4, 5, 6, 8, 16)

    fun parseSubChunk(r: Reader): BlockSubChunk {
        val ver = r.u8()
        if (ver != 8 && ver != 9) throw MalformedException("subchunk ver=$ver at ${r.offset - 1}")
        val count = r.u8()
        if (count > 8) throw MalformedException("storageCount=$count")
        val out = ArrayList<BlockStorage>(count)
        repeat(count) { out.add(parseBlockStorage(r)) }
        return BlockSubChunk(out)
    }

    fun parseBlockStorage(r: Reader): BlockStorage {
        val header = r.u8()
        val bpb = header shr 1
        val flag = header and 1
        val wc = wordCount(bpb)
        val words = IntArray(wc) { r.intLE() }
        val n = if (bpb == 0) 1 else r.svarint()
        if (n < 0 || n > 4096) throw MalformedException("paletteSize=$n bpb=$bpb")
        return if (flag == 0) {
            val names = ArrayList<String>(n)
            repeat(n) { names.add(readNbtEntryName(r)) }
            BlockStorage(bpb, words, names)
        } else {
            val names = ArrayList<String>(n)
            repeat(n) { names.add("runtime#" + r.svarint()) }
            BlockStorage(bpb, words, names)
        }
    }

    fun parseBiomeStorage(r: Reader): BiomeStorage {
        val header = r.u8()
        val bpb = header shr 1
        val wc = wordCount(bpb)
        val words = IntArray(wc) { r.intLE() }
        val n = if (bpb == 0) 1 else r.svarint()
        if (n < 0 || n > 4096) throw MalformedException("biomePalette=$n")
        val ids = ArrayList<Int>(n)
        repeat(n) { ids.add(r.svarint()) }
        return BiomeStorage(bpb, words, ids)
    }










    fun readNbtEntryName(r: Reader): String {
        val tag = r.u8()
        if (tag != 10) throw MalformedException("palette entry tag=$tag at ${r.offset - 1}")
        r.varString()                     
        var name: String? = null
        while (true) {
            val t = r.u8()
            if (t == 0) break
            val field = r.varString()
            if (field == "name") {
                if (t != 8) throw MalformedException("name tag=$t")
                name = r.varString()
            } else {
                skipNbtValue(r, t)
            }
        }
        val raw = name ?: throw MalformedException("palette entry without name")
        return if (':' in raw) raw else "minecraft:$raw"
    }

    fun skipNbtValue(r: Reader, type: Int) {
        when (type) {
            1 -> r.u8()
            2, 3 -> r.svarint()
            4 -> r.svarlong()
            5 -> r.bytes(4)
            6 -> r.bytes(8)
            7 -> r.bytes(r.uvarint())
            8 -> r.varString()
            9 -> {
                val elem = r.u8()
                val len = r.uvarint()
                if (len < 0 || len > 1_000_000) throw MalformedException("list len=$len")
                repeat(len) { skipNbtValueNoName(r, elem) }
            }
            10 -> {
                while (true) {
                    val t = r.u8()
                    if (t == 0) break
                    r.varString()
                    skipNbtValue(r, t)
                }
            }
            else -> throw MalformedException("nbt type=$type")
        }
    }

    private fun skipNbtValueNoName(r: Reader, type: Int) {
        when (type) {
            1 -> r.u8()
            2, 3 -> r.svarint()
            4 -> r.svarlong()
            5 -> r.bytes(4)
            6 -> r.bytes(8)
            7 -> r.bytes(r.uvarint())
            8 -> r.varString()
            9 -> {
                val elem = r.u8()
                val len = r.uvarint()
                repeat(len) { skipNbtValueNoName(r, elem) }
            }
            10 -> {
                while (true) {
                    val t = r.u8()
                    if (t == 0) break
                    r.varString()
                    skipNbtValue(r, t)
                }
            }
            0 -> Unit                                 
            else -> throw MalformedException("nbt elem type=$type")
        }
    }







    fun paletteIndexAt(s: BlockStorage, x: Int, y: Int, z: Int): Int {
        if (s.bitsPerBlock == 0) return 0
        val blockIndex = (x and 15) + ((z and 15) shl 4) + ((y and 15) shl 8)
        val bitPos = blockIndex * s.bitsPerBlock
        val w = bitPos ushr 5
        val off = bitPos and 31
        var v = s.words[w] ushr off
        if (off + s.bitsPerBlock > 32) {
            v = v or (s.words[w + 1] shl (32 - off))
        }
        val mask = if (s.bitsPerBlock >= 32) -1 else (1 shl s.bitsPerBlock) - 1
        return v and mask
    }
}
