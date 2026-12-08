package com.dantekt.roselauncher.game.registry

import android.content.Context
import android.util.Log
import org.cloudburstmc.nbt.NBTInputStream
import org.cloudburstmc.nbt.NbtList
import org.cloudburstmc.nbt.NbtMap
import org.cloudburstmc.protocol.common.DefinitionRegistry
import java.io.DataInputStream
import java.util.zip.GZIPInputStream











class BlockMapping(
    val assetVersion: Short,
    private val runtimeToGameMap: Map<Int, Entry>
) : DefinitionRegistry<org.cloudburstmc.protocol.bedrock.data.definitions.BlockDefinition> {

    data class Entry(
        val definition: BlockDefinition,
        val states: NbtMap,
        val version: Int
    )

    private val gameToRuntimeMap = HashMap<BlockDefinition, Int>(runtimeToGameMap.size)

    init {
        runtimeToGameMap.forEach { (k, v) -> gameToRuntimeMap[v.definition] = k }
    }

    val size: Int
        get() = runtimeToGameMap.size

    override fun getDefinition(runtimeId: Int): BlockDefinition {
        return runtimeToGameMap[runtimeId]?.definition ?: UnknownBlockDefinition(runtimeId)
    }


    fun getEntry(runtimeId: Int): Entry? = runtimeToGameMap[runtimeId]


    fun identifier(runtimeId: Int): String =
        runtimeToGameMap[runtimeId]?.definition?.identifier ?: "minecraft:unknown"

    fun contains(runtimeId: Int): Boolean = runtimeToGameMap.containsKey(runtimeId)


    fun snapshot(): List<BlockDefinition> =
        ArrayList<BlockDefinition>(runtimeToGameMap.size).also { out ->
            runtimeToGameMap.values.forEach { out.add(it.definition) }
        }

    override fun isRegistered(definition: org.cloudburstmc.protocol.bedrock.data.definitions.BlockDefinition): Boolean {
        if (definition is UnknownBlockDefinition) return true
        val id = definition.runtimeId
        return runtimeToGameMap[id]?.definition == definition
    }

    companion object {
        private const val TAG = "BlockMapping"

        fun read(context: Context, version: Short): BlockMapping {
            val path = "mcpedata/blocks/runtime_block_states_$version.dat"
            context.assets.open(path).use { stream ->
                GZIPInputStream(stream).use { gzipStream ->
                    NBTInputStream(DataInputStream(gzipStream)).use { nbtInput ->
                        @Suppress("unchecked_cast")
                        val tag = nbtInput.readTag() as NbtList<NbtMap>
                        val runtimeToBlock = HashMap<Int, Entry>(tag.size)

                        tag.forEach { subtag ->
                            val runtime = subtag.getInt("runtimeId")
                            val name = subtag.getString("name", "minecraft:unknown")
                            val states = subtag.getCompound("states", NbtMap.EMPTY)
                            val ver = subtag.getInt("version", 0)
                            val def = BlockDefinition(runtime, name)

                            runtimeToBlock[runtime] = Entry(def, states, ver)
                        }

                        Log.i(TAG, "Loaded $path: ${runtimeToBlock.size} block states (asset v$version)")
                        if (runtimeToBlock.isEmpty()) {
                            Log.w(TAG, "Empty block palette in $path")
                        }
                        return BlockMapping(version, runtimeToBlock)
                    }
                }
            }
        }
    }
}
