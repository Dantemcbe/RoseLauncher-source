package com.dantekt.roselauncher.game.world

import com.dantekt.roselauncher.game.GameSession
import com.dantekt.roselauncher.game.entity.Entity
import com.dantekt.roselauncher.game.entity.EntityUnknown
import com.dantekt.roselauncher.game.entity.Item
import com.dantekt.roselauncher.game.entity.Player
import org.cloudburstmc.protocol.bedrock.packet.AddEntityPacket
import org.cloudburstmc.protocol.bedrock.packet.AddItemEntityPacket
import org.cloudburstmc.protocol.bedrock.packet.AddPlayerPacket
import org.cloudburstmc.protocol.bedrock.packet.BedrockPacket
import org.cloudburstmc.protocol.bedrock.packet.ChangeDimensionPacket
import org.cloudburstmc.protocol.bedrock.packet.CorrectPlayerMovePredictionPacket
import org.cloudburstmc.protocol.bedrock.packet.LevelChunkPacket
import org.cloudburstmc.protocol.bedrock.packet.MovePlayerPacket
import org.cloudburstmc.protocol.bedrock.packet.PlayerListPacket
import org.cloudburstmc.protocol.bedrock.packet.RemoveEntityPacket
import org.cloudburstmc.protocol.bedrock.packet.StartGamePacket
import org.cloudburstmc.protocol.bedrock.packet.SubChunkPacket
import org.cloudburstmc.protocol.bedrock.packet.TakeItemEntityPacket
import org.cloudburstmc.protocol.bedrock.packet.UpdateBlockPacket
import org.cloudburstmc.protocol.bedrock.packet.UpdateSubChunkBlocksPacket
import com.dantekt.roserelay.logger.PacketLogger
import com.dantekt.roselauncher.game.world.chunk.ChunkManager
import io.netty.buffer.ByteBuf
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

@Suppress("MemberVisibilityCanBePrivate")
class Level(val session: GameSession) {

    val entityMap = ConcurrentHashMap<Long, Entity>()

    val playerMap = ConcurrentHashMap<UUID, PlayerListPacket.Entry>()


    val chunks = ChunkManager(session)


    @Volatile var dimension: Int = -1
        private set




    val chunksReceived = AtomicLong(0)
    val subChunksReceived = AtomicLong(0)
    val blockUpdatesReceived = AtomicLong(0)

    fun onDisconnect() {
        clearWorld()
    }

    fun clearWorld() {
        entityMap.clear()
        playerMap.clear()
        dimension = -1
        chunks.clear()
        chunksReceived.set(0)
        subChunksReceived.set(0)
        blockUpdatesReceived.set(0)
    }

    fun onPacketBound(packet: BedrockPacket) {
        when (packet) {
            is StartGamePacket -> {
                clearWorld()
                dimension = packet.dimensionId
            }

            is ChangeDimensionPacket -> {


                clearWorld()
                dimension = packet.dimension
                PacketLogger.event("dimension changed dim=${packet.dimension} respawn=${packet.isRespawn} pos=${packet.position}")
            }

            is AddEntityPacket -> {
                val entity = EntityUnknown(
                    packet.runtimeEntityId,
                    packet.uniqueEntityId,
                    packet.identifier
                ).apply {
                    move(packet.position)
                    rotate(packet.rotation)
                    handleSetData(packet.metadata)
                    handleSetAttribute(packet.attributes)
                }
                entityMap[packet.runtimeEntityId] = entity
            }

            is AddItemEntityPacket -> {
                val entity = Item(packet.runtimeEntityId, packet.uniqueEntityId).apply {
                    move(packet.position)
                    handleSetData(packet.metadata)
                }
                entityMap[packet.runtimeEntityId] = entity
            }

            is AddPlayerPacket -> {
                val entity = Player(
                    packet.runtimeEntityId,
                    packet.uniqueEntityId,
                    packet.uuid,
                    packet.username
                ).apply {
                    move(packet.position)
                    rotate(packet.rotation)
                    handleSetData(packet.metadata)
                }
                entityMap[packet.runtimeEntityId] = entity
            }

            is RemoveEntityPacket -> {
                val entityToRemove =
                    entityMap.values.find { it.uniqueEntityId == packet.uniqueEntityId } ?: return
                entityMap.remove(entityToRemove.runtimeEntityId)
            }

            is TakeItemEntityPacket -> {
                entityMap.remove(packet.itemRuntimeEntityId)
            }

            is MovePlayerPacket -> {



                if (packet.runtimeEntityId == session.localPlayer.runtimeEntityId) {
                    PacketLogger.event(
                        "server correction MovePlayer mode=${packet.mode} " +
                            "pos=${packet.position} rot=${packet.rotation} tick=${packet.tick}"
                    )
                }
            }

            is CorrectPlayerMovePredictionPacket -> {

                PacketLogger.event(
                    "server correction Predict pos=${packet.position} " +
                        "delta=${packet.delta} onGround=${packet.isOnGround} tick=${packet.tick}"
                )
            }

            is PlayerListPacket -> {                                                                                  


                var adds = 0
                var removes = 0
                packet.entries.forEach {
                    val action = it.action ?: packet.action
                    if (action == PlayerListPacket.Action.ADD) {
                        playerMap[it.uuid] = it
                        adds++
                    } else {
                        playerMap.remove(it.uuid)
                        removes++
                    }
                }

                PacketLogger.event("playerlist adds=$adds removes=$removes tracked=${playerMap.size}")
            }

            is LevelChunkPacket -> {
                chunksReceived.incrementAndGet()

                val bytes = copyBytes(packet.data)
                if (bytes != null) {
                    chunks.putChunkBytes(
                        packet.chunkX, packet.chunkZ, bytes,
                        packet.subChunksLength, packet.dimension
                    )
                }
            }

            is SubChunkPacket -> {
                subChunksReceived.incrementAndGet()
                for (entry in packet.subChunks) {
                    val pos = entry.position ?: continue
                    val bytes = copyBytes(entry.data) ?: continue
                    chunks.putSubChunkBytes(pos.x, pos.z, pos.y, bytes)
                }
            }

            is UpdateBlockPacket -> {
                blockUpdatesReceived.incrementAndGet()
                val pos = packet.blockPosition
                val id = runCatching { packet.definition?.runtimeId }.getOrNull()
                if (pos != null && id != null) {
                    chunks.applyBlockUpdate(pos.x, pos.y, pos.z, session.blockIdentifier(id))
                }
            }

            is UpdateSubChunkBlocksPacket -> {
                val total = packet.standardBlocks.size + packet.extraBlocks.size
                blockUpdatesReceived.addAndGet(total.toLong())
                for (e in packet.standardBlocks) applyBlockChange(e.position, e.definition?.runtimeId)
                for (e in packet.extraBlocks) applyBlockChange(e.position, e.definition?.runtimeId)
            }

            else -> {
                entityMap.values.forEach { entity ->
                    entity.onPacketBound(packet)
                }
            }
        }
    }

    private fun applyBlockChange(pos: org.cloudburstmc.math.vector.Vector3i?, runtimeId: Int?) {
        if (pos == null || runtimeId == null) return
        chunks.applyBlockUpdate(pos.x, pos.y, pos.z, session.blockIdentifier(runtimeId))
    }


    private fun copyBytes(buf: ByteBuf?): ByteArray? {
        if (buf == null) return null
        val len = buf.readableBytes()
        if (len <= 0) return ByteArray(0)
        val out = ByteArray(len)
        buf.getBytes(buf.readerIndex(), out)
        return out
    }

}