package com.dantekt.roselauncher.game

import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue












object KeyBindManager {


    var listeningModule: Module? by mutableStateOf(null)
        private set







    var onListeningChanged: ((listening: Boolean) -> Unit)? = null

    fun keyName(keyCode: Int): String {
        if (keyCode == 0) return "NONE"
        return try {
            KeyEvent.keyCodeToString(keyCode)?.removePrefix("KEYCODE_") ?: "KEY_$keyCode"
        } catch (_: Exception) {
            "KEY_$keyCode"
        }
    }

    fun startListening(module: Module) {
        listeningModule = module
        runCatching { onListeningChanged?.invoke(true) }
    }

    fun cancelListening() {
        if (listeningModule != null) {
            listeningModule = null
            runCatching { onListeningChanged?.invoke(false) }
        }
    }

    fun clearBind(module: Module) {
        module.keyBind = 0
        if (listeningModule == module) {
            listeningModule = null
            runCatching { onListeningChanged?.invoke(false) }
        }
        runCatching { ModuleManager.saveConfig() }
    }

    private fun onBindCaptured(module: Module, keyCode: Int) {

        if (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_ESCAPE) {
            listeningModule = null
            runCatching { onListeningChanged?.invoke(false) }
            return
        }
        module.keyBind = keyCode
        listeningModule = null
        runCatching { onListeningChanged?.invoke(false) }
        runCatching { ModuleManager.saveConfig() }
    }




    fun handleKeyDown(keyCode: Int, repeatCount: Int = 0): Boolean {
        if (repeatCount != 0) return false                          
        listeningModule?.let {
            onBindCaptured(it, keyCode)
            return true
        }
        if (keyCode == 0 || keyCode == KeyEvent.KEYCODE_UNKNOWN) return false
        var handled = false
        ModuleManager.modules.forEach { module ->
            if (module.keyBind == keyCode) {
                module.isEnabled = !module.isEnabled
                handled = true
            }
        }
        return handled
    }
}
