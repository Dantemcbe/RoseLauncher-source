package com.dantekt.roselauncher.game

import android.content.Context
import android.net.Uri
import com.dantekt.roselauncher.game.config.ConfigManager
import com.dantekt.roselauncher.game.module.combat.AimAssistModule
import com.dantekt.roselauncher.game.module.combat.KillAuraModule
import com.dantekt.roselauncher.game.module.misc.ChestStealerModule
import com.dantekt.roselauncher.game.module.misc.ChunkDebugModule
import com.dantekt.roselauncher.game.module.misc.PacketLoggerModule
import com.dantekt.roselauncher.game.module.visual.ESPModule
import com.dantekt.roselauncher.game.module.visual.BlockESPModule

object ModuleManager {

    private val _modules: MutableList<Module> = ArrayList()

    val modules: List<Module> = _modules

    init {
        with(_modules) {
            add(AimAssistModule())
            add(KillAuraModule())
            add(ESPModule())
            add(BlockESPModule())
            add(ChestStealerModule())
            add(ChunkDebugModule())
            add(PacketLoggerModule())
        }
    }







    fun saveConfig() {
        ConfigManager.saveActive()
    }

    fun loadConfig() {
        ConfigManager.loadActive()
    }

    fun exportConfig(): String {
        return ConfigManager.exportCurrent()
    }

    fun importConfig(configStr: String) {
        ConfigManager.importCurrent(configStr)
    }

    fun exportConfigToFile(context: Context, fileName: String): Boolean {
        return ConfigManager.exportToFile(context, fileName)
    }

    fun importConfigFromFile(context: Context, uri: Uri): Boolean {
        return ConfigManager.importFromFile(context, uri)
    }
}
