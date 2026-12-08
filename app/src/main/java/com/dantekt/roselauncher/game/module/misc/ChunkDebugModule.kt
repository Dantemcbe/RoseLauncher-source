package com.dantekt.roselauncher.game.module.misc

import android.util.Log
import com.dantekt.roselauncher.application.AppContext
import com.dantekt.roselauncher.game.InterceptablePacket
import com.dantekt.roselauncher.game.Module
import com.dantekt.roselauncher.game.ModuleCategory
import com.dantekt.roselauncher.game.world.chunk.ChunkPayloadParser
import com.dantekt.roserelay.logger.PacketLogger
import io.netty.buffer.ByteBuf
import org.cloudburstmc.protocol.bedrock.packet.ChangeDimensionPacket
import org.cloudburstmc.protocol.bedrock.packet.ChunkRadiusUpdatedPacket
import org.cloudburstmc.protocol.bedrock.packet.LevelChunkPacket
import org.cloudburstmc.protocol.bedrock.packet.NetworkChunkPublisherUpdatePacket
import org.cloudburstmc.protocol.bedrock.packet.RequestChunkRadiusPacket
import org.cloudburstmc.protocol.bedrock.packet.StartGamePacket
import org.cloudburstmc.protocol.bedrock.packet.SubChunkPacket
import org.cloudburstmc.protocol.bedrock.packet.UpdateBlockPacket
import org.cloudburstmc.protocol.bedrock.packet.UpdateSubChunkBlocksPacket
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong















class ChunkDebugModule : Module("chunk_debug", ModuleCategory.Misc, defaultEnabled = false) {

    private val saveRaw by boolValue("save_raw", true)
    private val maxSnapshots by intValue("max_snapshots", 200, 0..2000)
    private val logUpdates by boolValue("log_updates", false)

    private val levelChunks = AtomicLong(0)
    private val subChunks = AtomicLong(0)
    private val subChunkEntries = AtomicLong(0)
    private val blockUpdates = AtomicLong(0)
    private val snapshotsSaved = AtomicLong(0)
    private val snapshotsSkipped = AtomicLong(0)

    private val ioExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "RoseChunkDebug").apply { isDaemon = true }
    }

    @Volatile
    private var sessionDir: File? = null

    private fun snapshotsDir(): File {
        val base = AppContext.instance.getExternalFilesDir("chunk_snapshots")
            ?: File(AppContext.instance.filesDir, "chunk_snapshots")
        val dir = sessionDir ?: run {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val created = File(base, "session_$stamp").also { it.mkdirs() }
            sessionDir = created
            created
        }
        return dir
    }


    private fun copyBytes(buf: ByteBuf?): ByteArray? {
        if (buf == null) return null
        val len = buf.readableBytes()
        if (len <= 0) return ByteArray(0)
        val out = ByteArray(len)
        buf.getBytes(buf.readerIndex(), out)
        return out
    }

    private fun hexHead(bytes: ByteArray?, max: Int = 32): String {
        if (bytes == null) return "null"
        if (bytes.isEmpty()) return "empty"
        val take = minOf(bytes.size, max)
        val sb = StringBuilder(take * 3)
        for (i in 0 until take) {
            if (i > 0) sb.append(' ')
            sb.append("%02x".format(bytes[i].toInt() and 0xFF))
        }
        if (bytes.size > max) sb.append(" (+${bytes.size - max})")
        return sb.toString()
    }

    private fun saveSnapshot(name: String, payload: ByteArray?, metaJson: String) {
        if (!saveRaw || payload == null) {
            if (payload == null) snapshotsSkipped.incrementAndGet()
            return
        }
        val dir = snapshotsDir()
        val max = maxSnapshots
        ioExecutor.execute {
            try {
                if (max > 0) pruneOld(dir, max)
                File(dir, "$name.bin").writeBytes(payload)
                File(dir, "$name.meta.json").writeText(metaJson)
                snapshotsSaved.incrementAndGet()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to save chunk snapshot $name", e)
            }
        }
    }

    private fun pruneOld(dir: File, keep: Int) {
        try {
            val bins = dir.listFiles { f -> f.isFile && f.name.endsWith(".bin") }
                ?.sortedBy { it.lastModified() } ?: return
            val excess = bins.size - keep + 1
            for (i in 0 until excess) {
                val bin = bins[i]
                runCatching { bin.delete() }
                runCatching { File(bin.parent, bin.nameWithoutExtension + ".meta.json").delete() }
            }
        } catch (_: Exception) {
        }
    }

    private fun protocolVersion(): Int =
        if (isSessionCreated) runCatching { session.protocolVersion }.getOrDefault(-1) else -1

    private fun blockPaletteInfo(): String =
        if (isSessionCreated && runCatching { session.blockMapping }.getOrNull() != null) {
            runCatching {
                val m = session.blockMapping
                "assetV=${m.assetVersion} states=${m.size}"
            }.getOrDefault("n/a")
        } else "n/a"

    override fun beforePacketBound(interceptablePacket: InterceptablePacket) {
        if (!isEnabled) return
        when (val packet = interceptablePacket.packet) {
            is LevelChunkPacket -> onLevelChunk(packet)
            is SubChunkPacket -> onSubChunk(packet)
            is UpdateBlockPacket -> onUpdateBlock(packet)
            is UpdateSubChunkBlocksPacket -> onUpdateSubChunkBlocks(packet)
            is RequestChunkRadiusPacket ->
                PacketLogger.event("chunk radius req=${packet.radius} max=${packet.maxRadius}")
            is ChunkRadiusUpdatedPacket ->
                PacketLogger.event("chunk radius updated radius=${packet.radius}")
            is NetworkChunkPublisherUpdatePacket ->
                PacketLogger.event(
                    "chunk publisher pos=${packet.position} radius=${packet.radius} " +
                        "saved=${packet.savedChunks.size}"
                )
            is ChangeDimensionPacket ->
                PacketLogger.event(
                    "chunk dim-change dim=${packet.dimension} respawn=${packet.isRespawn} " +
                        "chunks=${levelChunks.get()} subs=${subChunks.get()}"
                )
            is StartGamePacket ->
                PacketLogger.event(
                    "chunk start dim=${packet.dimensionId} world=${packet.levelName} " +
                        "pos=${packet.playerPosition}"
                )
        }
    }

    private fun onLevelChunk(packet: LevelChunkPacket) {
        val n = levelChunks.incrementAndGet()
        if (isSessionCreated) session.level.chunksReceived.incrementAndGet()

        val payload = copyBytes(packet.data)
        val len = payload?.size ?: -1
        PacketLogger.event(
            "chunk level n=$n x=${packet.chunkX} z=${packet.chunkZ} " +
                "dim=${packet.dimension} subs=${packet.subChunksLength} " +
                "bytes=$len cache=${packet.isCachingEnabled} " +
                "blobs=${packet.blobIds.size} reqSub=${packet.isRequestSubChunks} " +
                "head=[${hexHead(payload)}]"
        )

        val meta = buildString {
            append("{\"kind\":\"level_chunk\",")
            append("\"x\":${packet.chunkX},\"z\":${packet.chunkZ},")
            append("\"dimension\":${packet.dimension},")
            append("\"subChunksLength\":${packet.subChunksLength},")
            append("\"cachingEnabled\":${packet.isCachingEnabled},")
            append("\"requestSubChunks\":${packet.isRequestSubChunks},")
            append("\"subChunkLimit\":${packet.subChunkLimit},")
            append("\"blobIds\":[${packet.blobIds.joinToString(",")}],")
            append("\"dataLen\":$len,")
            append("\"protocol\":${protocolVersion()},")
            append("\"palette\":\"${blockPaletteInfo()}\",")
            append("\"ts\":${System.currentTimeMillis()}}")
        }
        saveSnapshot("chunk_${packet.chunkX}_${packet.chunkZ}_$n", payload, meta)



        val bytes = payload
        if (bytes != null) {
            val subs = packet.subChunksLength
            ioExecutor.execute {
                try {
                    val parsed = ChunkPayloadParser.parseLevelChunk(bytes, subs)
                    var storages = 0
                    var entries = 0
                    for (s in parsed.subchunks) {
                        storages += s.storages.size
                        for (st in s.storages) entries += st.palette.size
                    }
                    PacketLogger.event(
                        "chunk parsed x=${packet.chunkX} z=${packet.chunkZ} " +
                            "subs=${parsed.subchunks.size}/$subs storages=$storages " +
                            "palEntries=$entries biomes=${parsed.biomes.size}"
                    )
                } catch (e: Exception) {
                    PacketLogger.event(
                        "chunk parse FAIL x=${packet.chunkX} z=${packet.chunkZ} " +
                            "subs=$subs bytes=${bytes.size} err=${e.message}"
                    )
                }
            }
        }
    }

    private fun onSubChunk(packet: SubChunkPacket) {
        val n = subChunks.incrementAndGet()
        if (isSessionCreated) session.level.subChunksReceived.incrementAndGet()

        PacketLogger.event(
            "chunk sub n=$n dim=${packet.dimension} entries=${packet.subChunks.size} " +
                "cache=${packet.isCacheEnabled} center=${packet.centerPosition}"
        )
        packet.subChunks.forEachIndexed { index, entry ->
            subChunkEntries.incrementAndGet()
            val payload = copyBytes(entry.data)
            val len = payload?.size ?: -1
            PacketLogger.event(
                "chunk sub-entry n=$n#$index pos=${entry.position} " +
                    "res=${entry.result} bytes=$len h=${entry.heightMapType} " +
                    "blob=${entry.blobId} head=[${hexHead(payload)}]"
            )
            val pos = entry.position
            val meta = buildString {
                append("{\"kind\":\"sub_chunk\",")
                append("\"x\":${pos?.x},\"y\":${pos?.y},\"z\":${pos?.z},")
                append("\"dimension\":${packet.dimension},")
                append("\"result\":\"${entry.result}\",")
                append("\"heightMap\":\"${entry.heightMapType}\",")
                append("\"blobId\":${entry.blobId ?: "null"},")
                append("\"dataLen\":$len,")
                append("\"protocol\":${protocolVersion()},")
                append("\"palette\":\"${blockPaletteInfo()}\",")
                append("\"ts\":${System.currentTimeMillis()}}")
            }
            saveSnapshot("sub_${pos?.x}_${pos?.y}_${pos?.z}_${n}_$index", payload, meta)
        }
    }

    private fun onUpdateBlock(packet: UpdateBlockPacket) {
        blockUpdates.incrementAndGet()
        if (isSessionCreated) session.level.blockUpdatesReceived.incrementAndGet()
        if (!logUpdates) return
        val def = runCatching { packet.definition }.getOrNull()
        PacketLogger.event(
            "chunk update pos=${packet.blockPosition} runtime=${def?.runtimeId} " +
                "layer=${packet.dataLayer} flags=${packet.flags}"
        )
    }

    private fun onUpdateSubChunkBlocks(packet: UpdateSubChunkBlocksPacket) {
        blockUpdates.addAndGet((packet.standardBlocks.size + packet.extraBlocks.size).toLong())
        if (isSessionCreated) {
            session.level.blockUpdatesReceived.addAndGet(
                (packet.standardBlocks.size + packet.extraBlocks.size).toLong()
            )
        }
        if (!logUpdates) return
        PacketLogger.event(
            "chunk sub-update pos=${packet.position} " +
                "std=${packet.standardBlocks.size} extra=${packet.extraBlocks.size}"
        )
    }

    override fun onEnabled() {
        super.onEnabled()
        runCatching { snapshotsDir().mkdirs() }
        PacketLogger.event(
            "chunk-debug on saveRaw=$saveRaw max=$maxSnapshots dir=${sessionDir?.absolutePath}"
        )
    }

    override fun onDisabled() {
        super.onDisabled()
        PacketLogger.event(
            "chunk-debug off chunks=${levelChunks.get()} subs=${subChunks.get()} " +
                "entries=${subChunkEntries.get()} updates=${blockUpdates.get()} " +
                "saved=${snapshotsSaved.get()} skipped=${snapshotsSkipped.get()}"
        )
    }

    override fun onDisconnect(reason: String) {
        PacketLogger.event(
            "chunk-debug disconnect reason=$reason chunks=${levelChunks.get()} " +
                "subs=${subChunks.get()} saved=${snapshotsSaved.get()}"
        )

        sessionDir = null
    }

    companion object {
        private const val TAG = "ChunkDebug"
    }
}
