package com.dantekt.roselauncher.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.dantekt.roselauncher.overlay.OverlayWindow
import com.dantekt.roselauncher.overlay.gui.classic.OverlayShortcutButton
import com.dantekt.roselauncher.overlay.gui.clickgui.ClickGUIShortcutButton
import com.dantekt.roselauncher.overlay.gui.rose.RoseShortcutButton
import com.dantekt.roselauncher.util.translatedSelf
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.put

abstract class Module(
    val name: String,
    val category: ModuleCategory,
    defaultEnabled: Boolean = false,
    val private: Boolean = false
) : InterruptiblePacketHandler,
    AutoConfiguration {

    open lateinit var session: GameSession

    private var _isEnabled by mutableStateOf(defaultEnabled)

    var isEnabled: Boolean
        get() = _isEnabled
        set(value) {
            _isEnabled = value
            if (value) {
                onEnabled()
            } else {
                onDisabled()
            }
        }

    val isSessionCreated: Boolean
        get() = ::session.isInitialized

    var isExpanded by mutableStateOf(false)

    var isShortcutDisplayed by mutableStateOf(false)


    var keyBind by mutableStateOf(0)

    var shortcutX = 0

    var shortcutY = 100

    val overlayShortcutButton by lazy { OverlayShortcutButton(this) }

    val roseShortcutButton by lazy { RoseShortcutButton(this) }

    val clickGUIShortcutButton by lazy { ClickGUIShortcutButton(this) }

    override val values: MutableList<Value<*>> = ArrayList()

    open fun onEnabled() {
        sendToggleMessage(true)
    }

    open fun onDisabled() {
        sendToggleMessage(false)
    }

    fun toggle() {
        isEnabled = !isEnabled
    }


    fun handleKeyBind(keyCode: Int): Boolean {
        if (keyCode != 0 && keyBind == keyCode) {
            toggle()
            return true
        }
        return false
    }

    open fun toJson() = buildJsonObject {
        put("state", isEnabled)
        put("bind", keyBind)
        put("values", buildJsonObject {
            values.forEach { value ->
                put(value.name, value.toJson())
            }
        })
        if (true) {
            put("shortcut", buildJsonObject {
                put("x", shortcutX)
                put("y", shortcutY)
                put("visible", isShortcutDisplayed)
            })
        }
    }

    open fun fromJson(jsonElement: JsonElement) {
        if (jsonElement is JsonObject) {
            isEnabled = (jsonElement["state"] as? JsonPrimitive)?.boolean ?: isEnabled
            keyBind = (jsonElement["bind"] as? JsonPrimitive)?.int ?: 0
            (jsonElement["values"] as? JsonObject)?.let {
                it.forEach { jsonObject ->
                    val value = getValue(jsonObject.key) ?: return@forEach
                    try {
                        value.fromJson(jsonObject.value)
                    } catch (e: Throwable) {
                        value.reset()
                    }
                }
            }
            (jsonElement["shortcut"] as? JsonObject)?.let {
                shortcutX = (it["x"] as? JsonPrimitive)?.int ?: shortcutX
                shortcutY = (it["y"] as? JsonPrimitive)?.int ?: shortcutY

                isShortcutDisplayed = (it["visible"] as? JsonPrimitive)?.boolean ?: true
            } ?: run {
                isShortcutDisplayed = false
            }
        }
    }

    private fun sendToggleMessage(enabled: Boolean) {
        if (!isSessionCreated) {
            return
        }

        val stateText = if (enabled) "enabled".translatedSelf else "disabled".translatedSelf
        val status = (if (enabled) "§a" else "§c") + stateText
        val moduleName = name.translatedSelf
        val message = "§l§b[RoseLauncher] §r§7${moduleName} §8» $status"

        session.displayClientMessage(message)
    }

}