package com.dantekt.roselauncher.game.config

import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import com.dantekt.roselauncher.application.AppContext
import com.dantekt.roselauncher.game.ModuleManager
import com.dantekt.roselauncher.overlay.OverlayManager
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.io.File

















object ConfigManager {

    const val CONFIG_VERSION = 1
    const val DEFAULT_CONFIG_NAME = "default"

    private const val LEGACY_FILE = "UserConfig.json"
    private const val ACTIVE_KEY = "active_config"
    private const val COLUMNS_KEY = "module_columns"

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    private val NAME_REGEX = Regex("^[A-Za-z0-9_\\- ]{1,32}$")

    fun sanitizeName(raw: String): String = raw.trim().take(32)

    fun isValidName(raw: String): Boolean {
        val name = sanitizeName(raw)
        return name.isNotEmpty() && NAME_REGEX.matches(name)
    }

    private fun settingsPrefs() =
        AppContext.instance.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private fun panelPrefs() =
        AppContext.instance.getSharedPreferences("clickgui_positions", Context.MODE_PRIVATE)

    fun configsDir(): File =
        AppContext.instance.filesDir.resolve("configs").apply { mkdirs() }

    fun getActiveName(): String {
        migrateLegacy()
        return settingsPrefs().getString(ACTIVE_KEY, DEFAULT_CONFIG_NAME) ?: DEFAULT_CONFIG_NAME
    }

    fun setActiveName(name: String) {
        settingsPrefs().edit { putString(ACTIVE_KEY, name) }
    }

    fun listConfigs(): List<String> {
        migrateLegacy()
        return configsDir()
            .listFiles { file -> file.isFile && file.extension == "json" }
            ?.map { it.nameWithoutExtension }
            ?.sorted()
            ?: emptyList()
    }

    fun configExists(name: String): Boolean =
        configsDir().resolve("$name.json").exists()


    fun loadActive() {
        migrateLegacy()
        val name = getActiveName()
        if (configExists(name)) {
            loadConfig(name)
        } else {
            saveConfig(name)
        }
    }


    fun saveActive(): Boolean =
        runCatching { saveConfig(getActiveName()) }.isSuccess

    fun loadConfig(name: String) {
        val clean = sanitizeName(name)
        require(isValidName(clean)) { "Invalid config name: $name" }
        val file = configsDir().resolve("$clean.json")
        require(file.exists()) { "Config not found: $clean" }
        val element = json.parseToJsonElement(file.readText())
        applyJson(element)
        setActiveName(clean)
    }

    fun saveConfig(name: String) {
        val clean = sanitizeName(name)
        require(isValidName(clean)) { "Invalid config name: $name" }
        configsDir().resolve("$clean.json").writeText(json.encodeToString(buildCurrentJson(clean)))
        setActiveName(clean)
    }


    fun createConfig(name: String) {
        val clean = sanitizeName(name)
        require(isValidName(clean)) { "Invalid config name: $name" }
        require(!configExists(clean)) { "Config already exists: $clean" }
        saveConfig(clean)
    }

    fun deleteConfig(name: String) {
        val clean = sanitizeName(name)
        require(configExists(clean)) { "Config not found: $clean" }
        configsDir().resolve("$clean.json").delete()
        val remaining = listConfigs()
        if (remaining.isEmpty()) {
            saveConfig(DEFAULT_CONFIG_NAME)
            return
        }
        if (getActiveName() == clean) {
            val next = if (DEFAULT_CONFIG_NAME in remaining) DEFAULT_CONFIG_NAME else remaining.first()
            loadConfig(next)
        }
    }

    fun exportCurrent(): String =
        json.encodeToString(buildCurrentJson(getActiveName()))

    fun importCurrent(configStr: String) {
        val element = json.parseToJsonElement(configStr)
        applyJson(element)
        saveActive()
    }

    fun exportToFile(context: Context, fileName: String): Boolean {
        return try {
            val clean = sanitizeName(fileName)
            require(isValidName(clean)) { "Invalid config name" }
            val dir = context.getExternalFilesDir("configs")
            dir?.mkdirs()
            File(dir, "$clean.json").writeText(exportCurrent())
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun importFromFile(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                importCurrent(input.bufferedReader().readText())
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun buildCurrentJson(name: String) = buildJsonObject {
        put("name", name)
        put("version", CONFIG_VERSION)
        put("modules", buildJsonObject {
            ModuleManager.modules.forEach {
                if (!it.private) {
                    put(it.name, it.toJson())
                }
            }
        })
        put("ui", buildJsonObject {
            put(COLUMNS_KEY, settingsPrefs().getInt(COLUMNS_KEY, 2).coerceIn(1, 3))
        })
        put("clickgui_panels", buildJsonObject {
            panelPrefs().all.forEach { (key, value) ->
                if (value is Int) {
                    put(key, value)
                }
            }
        })
    }

    private fun applyJson(element: kotlinx.serialization.json.JsonElement) {
        val root = element.jsonObject

        (root["modules"] as? JsonObject)?.let { modules ->
            ModuleManager.modules.forEach { module ->
                (modules[module.name] as? JsonObject)?.let {
                    runCatching { module.fromJson(it) }
                }
            }
        }

        (root["ui"] as? JsonObject)?.let { ui ->
            (ui[COLUMNS_KEY] as? JsonPrimitive)?.intOrNull?.let { columns ->
                settingsPrefs().edit { putInt(COLUMNS_KEY, columns.coerceIn(1, 3)) }
            }
        }

        (root["clickgui_panels"] as? JsonObject)?.let { panels ->
            panelPrefs().edit {
                panels.forEach { (key, value) ->
                    (value as? JsonPrimitive)?.intOrNull?.let { putInt(key, it) }
                }
            }
        }

        runCatching { OverlayManager.syncShortcutOverlays() }
    }





    private fun migrateLegacy() {
        val dir = configsDir()
        val legacy = dir.resolve(LEGACY_FILE)
        val target = dir.resolve("$DEFAULT_CONFIG_NAME.json")
        if (legacy.exists() && !target.exists()) {
            runCatching { legacy.copyTo(target, overwrite = false) }
        }
        if (settingsPrefs().contains(ACTIVE_KEY).not()) {
            setActiveName(DEFAULT_CONFIG_NAME)
        }
    }
}
