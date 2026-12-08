package com.dantekt.roserelay.definition

import org.cloudburstmc.nbt.NbtMap
import org.cloudburstmc.nbt.NbtType
import org.cloudburstmc.nbt.NbtUtils
import org.cloudburstmc.protocol.bedrock.data.definitions.BlockDefinition
import org.cloudburstmc.protocol.bedrock.data.definitions.ItemDefinition
import org.cloudburstmc.protocol.common.DefinitionRegistry
import org.cloudburstmc.protocol.common.NamedDefinition
import org.cloudburstmc.protocol.common.SimpleDefinitionRegistry
import java.io.InputStream


@Suppress("MemberVisibilityCanBePrivate")
object Definitions {

    var itemDefinitions: DefinitionRegistry<ItemDefinition> = SimpleDefinitionRegistry.builder<ItemDefinition>()
        .build()















    private val baseItemMap = java.util.concurrent.ConcurrentHashMap<Int, ItemDefinition>()
    private val serverItemMap = java.util.concurrent.ConcurrentHashMap<Int, ItemDefinition>()

    @Synchronized
    fun setBasePalette(items: List<ItemDefinition>): DefinitionRegistry<ItemDefinition> {
        baseItemMap.clear()
        for (definition in items) {
            baseItemMap[definition.runtimeId] = definition
        }
        itemDefinitions = buildItemRegistry()
        return itemDefinitions
    }

    @Synchronized
    fun setStartGameItems(items: List<ItemDefinition>): DefinitionRegistry<ItemDefinition> {

        serverItemMap.clear()
        for (definition in items) {
            serverItemMap[definition.runtimeId] = definition
        }
        itemDefinitions = buildItemRegistry()
        return itemDefinitions
    }

    @Synchronized
    fun addItemComponentItems(items: List<ItemDefinition>): DefinitionRegistry<ItemDefinition> {
        for (definition in items) {


            if (definition.runtimeId == 0) continue
            serverItemMap[definition.runtimeId] = definition
        }
        itemDefinitions = buildItemRegistry()
        return itemDefinitions
    }

    @Synchronized
    fun snapshotServerItems(): List<ItemDefinition> = ArrayList(serverItemMap.values)


    @Synchronized
    fun snapshotEffectiveItems(): List<ItemDefinition> {
        val merged = HashMap<Int, ItemDefinition>(baseItemMap.size + serverItemMap.size)
        merged.putAll(baseItemMap)
        merged.putAll(serverItemMap)
        return ArrayList(merged.values)
    }

    @Synchronized
    fun resetItemPalette() {
        baseItemMap.clear()
        serverItemMap.clear()
        itemDefinitions = SimpleDefinitionRegistry.builder<ItemDefinition>().build()
    }

    private fun buildItemRegistry(): DefinitionRegistry<ItemDefinition> {
        val builder = SimpleDefinitionRegistry.builder<ItemDefinition>()

        val merged = HashMap<Int, ItemDefinition>(baseItemMap.size + serverItemMap.size)
        merged.putAll(baseItemMap)
        merged.putAll(serverItemMap)
        for (definition in merged.values) {
            try {
                builder.add(definition)
            } catch (_: IllegalArgumentException) {

            }
        }
        return builder.build()
    }

    var blockDefinitions: DefinitionRegistry<BlockDefinition> =
        SimpleDefinitionRegistry.builder<BlockDefinition>()
            .build()

    var cameraPresetDefinitions: DefinitionRegistry<NamedDefinition> =
        SimpleDefinitionRegistry.builder<NamedDefinition>()
            .build()

    var blockDefinitionsHashed: DefinitionRegistry<BlockDefinition> =
        SimpleDefinitionRegistry.builder<BlockDefinition>()
            .build()

    fun loadBlockPalette() {
        Definitions::class.java.classLoader.getResourceAsStream("nbt/block_palette.nbt")?.let {
            val tag = loadGzipNBT(it)
            if (tag is NbtMap) {
                blockDefinitions = NbtBlockDefinitionRegistry(tag.getList("blocks", NbtType.COMPOUND), false)
                blockDefinitionsHashed = NbtBlockDefinitionRegistry(tag.getList("blocks", NbtType.COMPOUND), true)
            }
        }
    }

    private fun loadGzipNBT(stream: InputStream): Any {
        NbtUtils.createGZIPReader(stream).use { nbtInputStream ->
            return nbtInputStream.readTag()
        }
    }

}