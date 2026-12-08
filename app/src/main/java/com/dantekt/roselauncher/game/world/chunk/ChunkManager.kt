package com.dantekt.roselauncher.game.world.chunk

import android.util.Log
import com.dantekt.roselauncher.game.GameSession
import com.dantekt.roserelay.logger.PacketLogger
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong













class ChunkManager(val session: GameSession) {

    data class ChunkData(
        val x: Int,
        val z: Int,

        val yBase: Int,
        val subchunks: List<ChunkPayloadParser.BlockSubChunk>
    )

    companion object {
        private const val TAG = "ChunkManager"


        const val MAX_CHUNKS = 160

        private val EMPTY_SUBCHUNK = ChunkPayloadParser.BlockSubChunk(
            listOf(ChunkPayloadParser.BlockStorage(0, IntArray(0), listOf("minecraft:air")))
        )

        fun minYForDimension(dimension: Int): Int = when (dimension) {
            1 -> 0          
            2 -> 0       
            else -> -64                       
        }
    }

    private val map = ConcurrentHashMap<Long, ChunkData>()

    private val executor: ExecutorService = Executors.newSingleThreadExecutor { r ->
        Thread(r, "RoseChunkStore").apply { isDaemon = true }
    }

    val chunksStored = AtomicLong(0)
    val chunksDropped = AtomicLong(0)
    val parseErrors = AtomicLong(0)
    val blockUpdates = AtomicLong(0)

    val size: Int
        get() = map.size

    private fun key(x: Int, z: Int): Long =
        (x.toLong() shl 32) xor (z.toLong() and 0xFFFFFFFFL)

    fun clear() {
        map.clear()
    }



    fun putChunkBytes(cx: Int, cz: Int, payload: ByteArray, subChunkCount: Int, dimension: Int) {
        val yBase = minYForDimension(dimension)
        executor.execute {
            try {
                val parsed = ChunkPayloadParser.parseLevelChunk(payload, subChunkCount)
                map[key(cx, cz)] = ChunkData(cx, cz, yBase, parsed.subchunks)
                chunksStored.incrementAndGet()
                evictIfNeeded()
            } catch (e: Exception) {
                parseErrors.incrementAndGet()
                Log.w(TAG, "putChunk $cx,$cz subs=$subChunkCount bytes=${payload.size}: ${e.message}")
            }
        }
    }


    fun putSubChunkBytes(cx: Int, cz: Int, subY: Int, payload: ByteArray) {
        executor.execute {
            try {
                val r = ChunkPayloadParser.Reader(payload)
                val sub = ChunkPayloadParser.parseSubChunk(r)
                val k = key(cx, cz)
                val cur = map[k]
                if (cur == null) {

                    map[k] = ChunkData(cx, cz, subY * 16, listOf(sub))
                } else {
                    val idx = (subY * 16 - cur.yBase) / 16
                    valBooks(idx, cur, sub, k)
                }
                chunksStored.incrementAndGet()
                evictIfNeeded()
            } catch (e: Exception) {
                parseErrors.incrementAndGet()
                Log.w(TAG, "putSubChunk $cx,$cz y=$subY bytes=${payload.size}: ${e.message}")
            }
        }
    }

    private fun valBooks(idx: Int, cur: ChunkData, sub: ChunkPayloadParser.BlockSubChunk, k: Long) {
        if (idx < 0) return                                                          
        val list = cur.subchunks.toMutableList()
        while (list.size <= idx) {
            list.add(EMPTY_SUBCHUNK)
        }
        list[idx] = sub
        map[k] = cur.copy(subchunks = list)
    }

    fun applyBlockUpdate(x: Int, y: Int, z: Int, name: String) {
        executor.execute {
            blockUpdates.incrementAndGet()


            val c = map[key(x shr 4, z shr 4)] ?: return@execute
            val si = (y - c.yBase) / 16
            if (si < 0 || si >= c.subchunks.size) return@execute
            val sub = c.subchunks[si]
            if (sub.storages.isEmpty()) return@execute

            val li = if (layerName(sub, 0, x, y, z) == "minecraft:air" && sub.storages.size > 1) 1 else 0
            setPaletteName(c, si, li.coerceAtMost(sub.storages.size - 1), x, y, z, name)
        }
    }

    private fun layerName(
        c: ChunkData, si: Int, li: Int, x: Int, y: Int, z: Int
    ): String? = layerName(c.subchunks[si], li, x, y, z)

    private fun layerName(
        sub: ChunkPayloadParser.BlockSubChunk, li: Int, x: Int, y: Int, z: Int
    ): String? {
        if (li >= sub.storages.size) return null
        val s = sub.storages[li]
        if (s.palette.isEmpty()) return null
        val idx = ChunkPayloadParser.paletteIndexAt(s, x, y, z)
        return s.palette.getOrNull(idx)
    }







    private fun setPaletteName(c: ChunkData, si: Int, li: Int, x: Int, y: Int, z: Int, name: String) {
        val sub = c.subchunks[si]
        val s = sub.storages[li]
        if (s.bitsPerBlock == 0) {

            val old = s.palette.firstOrNull() ?: "minecraft:air"
            if (old == name) return
            val words = IntArray(128)

            val blockIndex = (x and 15) + ((z and 15) shl 4) + ((y and 15) shl 8)
            words[blockIndex ushr 5] = words[blockIndex ushr 5] or (1 shl (blockIndex and 31))
            val storages = sub.storages.toMutableList()
            storages[li] = ChunkPayloadParser.BlockStorage(1, words, listOf(old, name))
            replaceSub(c, si, sub.copy(storages = storages))
            return
        }
        val existing = s.palette.indexOf(name)
        if (existing >= 0) {
            writeIndex(c, si, li, x, y, z, existing)
            return
        }
        val capacity = 1 shl s.bitsPerBlock
        if (s.palette.size + 1 > capacity) return                                                    
        val words = s.words.copyOf()
        val storages = sub.storages.toMutableList()
        storages[li] = ChunkPayloadParser.BlockStorage(s.bitsPerBlock, words, s.palette + name)
        replaceSub(c, si, sub.copy(storages = storages))
        writeIndex(c, si, li, x, y, z, s.palette.size)
    }

    private fun writeIndex(c: ChunkData, si: Int, li: Int, x: Int, y: Int, z: Int, idx: Int) {
        val s = map[key(c.x, c.z)]?.subchunks?.getOrNull(si)?.storages?.getOrNull(li) ?: return
        if (s.bitsPerBlock == 0) return
        val blockIndex = (x and 15) + ((z and 15) shl 4) + ((y and 15) shl 8)
        val bitPos = blockIndex * s.bitsPerBlock
        val w = bitPos ushr 5
        val off = bitPos and 31
        val mask = if (s.bitsPerBlock >= 32) -1 else (1 shl s.bitsPerBlock) - 1
        s.words[w] = (s.words[w] and (mask shl off).inv()) or ((idx and mask) shl off)
        if (off + s.bitsPerBlock > 32 && w + 1 < s.words.size) {
            val spill = off + s.bitsPerBlock - 32
            val m2 = (1 shl spill) - 1
            s.words[w + 1] = (s.words[w + 1] and m2.inv()) or ((idx ushr (32 - off)) and m2)
        }
    }

    private fun replaceSub(c: ChunkData, si: Int, sub: ChunkPayloadParser.BlockSubChunk) {
        val cur = map[key(c.x, c.z)] ?: return
        if (si >= cur.subchunks.size) return
        val list = cur.subchunks.toMutableList()
        list[si] = sub
        map[key(c.x, c.z)] = cur.copy(subchunks = list)
    }




    fun getBlockName(x: Int, y: Int, z: Int): String? {
        val c = map[key(x shr 4, z shr 4)] ?: return null
        val si = (y - c.yBase) / 16
        if (si < 0 || si >= c.subchunks.size) return null
        val sub = c.subchunks[si]

        for (li in sub.storages.indices) {
            val n = layerName(sub, li, x, y, z) ?: continue
            if (n != "minecraft:air") return n
        }
        return "minecraft:air"
    }

    fun isAir(x: Int, y: Int, z: Int): Boolean = getBlockName(x, y, z) == "minecraft:air"



    private fun evictIfNeeded() {
        if (map.size <= MAX_CHUNKS) return
        val p = runCatching { session.localPlayer.vec3Position }.getOrNull()
        val px = (p?.x ?: 0f).toInt() shr 4
        val pz = (p?.z ?: 0f).toInt() shr 4
        val drop = map.keys
            .sortedByDescending { k ->
                val cx = (k shr 32).toInt()
                val cz = k.toInt()
                val dx = cx - px
                val dz = cz - pz
                dx * dx + dz * dz
            }
            .take(map.size - MAX_CHUNKS)
        drop.forEach { map.remove(it) }
        chunksDropped.addAndGet(drop.size.toLong())
        PacketLogger.event("chunks evicted ${drop.size}, stored=${map.size}")
    }
}
