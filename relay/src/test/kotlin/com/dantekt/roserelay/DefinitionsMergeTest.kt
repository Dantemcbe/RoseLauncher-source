package com.dantekt.roserelay

import com.dantekt.roserelay.definition.Definitions
import org.cloudburstmc.protocol.bedrock.data.definitions.ItemDefinition
import org.cloudburstmc.protocol.bedrock.data.definitions.SimpleItemDefinition
import org.cloudburstmc.protocol.bedrock.data.inventory.ItemVersion
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test








class DefinitionsMergeTest {

    private fun def(id: String, runtimeId: Int) =
        SimpleItemDefinition(id, runtimeId, ItemVersion.LEGACY, false, null)

    @Test
    fun `base palette survives empty startgame and merges with customs`() {
        Definitions.resetItemPalette()
        try {
            val vanillaSword = def("minecraft:iron_sword", 309)
            val vanillaAir = def("minecraft:air", 0)
            Definitions.setBasePalette(listOf(vanillaAir, vanillaSword))


            Definitions.setStartGameItems(emptyList())
            assertEquals(309, Definitions.itemDefinitions.getDefinition(309)?.runtimeId)
            assertEquals("minecraft:iron_sword", Definitions.itemDefinitions.getDefinition(309)?.identifier)


            val custom = def("hive:treasure_chest", 5000)
            Definitions.addItemComponentItems(listOf(custom))
            assertEquals("hive:treasure_chest", Definitions.itemDefinitions.getDefinition(5000)?.identifier)
            assertEquals("minecraft:iron_sword", Definitions.itemDefinitions.getDefinition(309)?.identifier)

            val effective = Definitions.snapshotEffectiveItems()
            assertTrue(effective.any { it.identifier == "minecraft:iron_sword" })
            assertTrue(effective.any { it.identifier == "hive:treasure_chest" })
        } finally {
            Definitions.resetItemPalette()
        }
    }

    @Test
    fun `server overlay wins conflicts and legacy zero ids are skipped`() {
        Definitions.resetItemPalette()
        try {
            Definitions.setBasePalette(listOf(def("minecraft:stone", 1)))

            val remapped = def("server:custom_stone", 1)
            val legacyZero = SimpleItemDefinition("server:legacy", 0, ItemVersion.LEGACY, true, null)
            Definitions.setStartGameItems(listOf(ItemDefinition.AIR, remapped))
            Definitions.addItemComponentItems(listOf(legacyZero))

            assertEquals("server:custom_stone", Definitions.itemDefinitions.getDefinition(1)?.identifier)

            assertEquals("minecraft:air", Definitions.itemDefinitions.getDefinition(0)?.identifier)
        } finally {
            Definitions.resetItemPalette()
        }
    }

    @Test
    fun `new startgame clears server overlay but keeps base`() {
        Definitions.resetItemPalette()
        try {
            Definitions.setBasePalette(listOf(def("minecraft:dirt", 3)))
            Definitions.setStartGameItems(listOf(def("server:one", 9000)))
            assertNotNull(Definitions.itemDefinitions.getDefinition(9000))


            Definitions.setStartGameItems(emptyList())
            assertNull(Definitions.itemDefinitions.getDefinition(9000))
            assertEquals("minecraft:dirt", Definitions.itemDefinitions.getDefinition(3)?.identifier)
        } finally {
            Definitions.resetItemPalette()
        }
    }
}
