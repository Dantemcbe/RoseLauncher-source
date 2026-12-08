package com.dantekt.roselauncher.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import com.google.gson.JsonParser
import com.dantekt.roselauncher.application.AppContext
import com.dantekt.roselauncher.service.RealmsManager
import com.dantekt.roserelay.codec.CodecRegistry
import com.dantekt.roserelay.util.AuthUtils
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.raphimc.minecraftauth.MinecraftAuth
import net.raphimc.minecraftauth.bedrock.BedrockAuthManager
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object AccountManager {

    private val coroutineScope =
        CoroutineScope(Dispatchers.IO + CoroutineName("AccountManagerCoroutine"))

    private val _accounts: MutableList<BedrockAuthManager> = mutableStateListOf()

    val accounts: List<BedrockAuthManager>
        get() = _accounts

    var isLoading by mutableStateOf(true)
        private set

    var selectedAccount: BedrockAuthManager? by mutableStateOf(null)
        private set


    private val _displayNames = mutableStateMapOf<BedrockAuthManager, String>()

    private val displayNameCache = ConcurrentHashMap<BedrockAuthManager, String>()


    private val accountFiles = ConcurrentHashMap<BedrockAuthManager, String>()

    private val TOKEN_REFRESH_INTERVAL_MS = TimeUnit.MINUTES.toMillis(30)

    private val TOKEN_REFRESH_THRESHOLD_MS = TimeUnit.HOURS.toMillis(2)

    init {


        coroutineScope.launch {
            try {
                migrateLegacyAccounts()
                val loaded = fetchAccounts()
                val selectedName = fetchSelectedDisplayName()
                withContext(Dispatchers.Main) {
                    loaded.forEach { (manager, initialName) ->
                        _accounts.add(manager)
                        accountFiles[manager] = "$initialName.json"
                        val resolved = resolveCachedName(manager, initialName)
                        displayNameCache[manager] = resolved
                        _displayNames[manager] = resolved
                    }
                    selectedAccount = loaded
                        .firstOrNull { (manager, _) ->
                            (_displayNames[manager] ?: displayNameCache[manager]) == selectedName
                        }?.first
                    isLoading = false
                }


                loaded.forEach { (manager, initialName) ->
                    ensureDisplayName(manager, initialName)
                }
                RealmsManager.updateSession(selectedAccount)
            } catch (e: Exception) {
                println("Failed to load accounts: ${e.message}")
                withContext(Dispatchers.Main) {
                    isLoading = false
                }
            }
        }

        startTokenRefreshScheduler()
    }


    private fun accountsDir(): File =
        File(AppContext.instance.filesDir, "accounts").apply { mkdirs() }

    private fun legacyAccountsDir(): File =
        File(AppContext.instance.cacheDir, "accounts")


    private fun migrateLegacyAccounts() {
        try {
            val legacy = legacyAccountsDir()
            if (!legacy.exists()) return
            val target = accountsDir()
            val files = legacy.listFiles() ?: return
            if (files.isEmpty()) return
            var moved = 0
            for (child in files) {
                if (!child.isFile) continue
                try {
                    val dest = target.resolve(child.name)
                    if (!dest.exists()) {
                        child.copyTo(dest)
                    }
                    moved++
                } catch (e: Exception) {
                    println("Migrate account failed ${child.name}: ${e.message}")
                }
            }
            if (moved > 0) {
                println("Migrated $moved accounts from cache to files")

                for (child in files) {
                    runCatching { if (target.resolve(child.name).exists()) child.delete() }
                }
                runCatching { target.resolve("Unknown.json").delete() }
            }
        } catch (e: Exception) {
            println("Account migration failed: ${e.message}")
        }
    }

    fun addAccount(authManager: BedrockAuthManager) {

        val displayName = runCatching {
            authManager.minecraftCertificateChain.cached.identityDisplayName
        }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: displayNameCache[authManager]
            ?: _displayNames[authManager]
            ?: "account_${Integer.toHexString(System.identityHashCode(authManager))}"

        val existingAccount = _accounts.find {
            (_displayNames[it] ?: displayNameCache[it] ?: getCachedDisplayName(it)) == displayName
        }
        if (existingAccount != null) {
            val oldFile = accountFiles.remove(existingAccount)
            displayNameCache.remove(existingAccount)
            Snapshot.withMutableSnapshot { _displayNames.remove(existingAccount) }
            _accounts.remove(existingAccount)
            if (oldFile != null) {
                runCatching { accountsDir().resolve(oldFile).delete() }
            }
        }

        displayNameCache[authManager] = displayName
        accountFiles[authManager] = "$displayName.json"
        if (!_accounts.contains(authManager)) {
            _accounts.add(authManager)
        }
        Snapshot.withMutableSnapshot { _displayNames[authManager] = displayName }

        coroutineScope.launch {

            val resolved = resolveAuthoritativeName(authManager, displayName)
            val finalFile = "$resolved.json"
            val prevFile = accountFiles.put(authManager, finalFile)
            withContext(Dispatchers.Main) {
                displayNameCache[authManager] = resolved
                _displayNames[authManager] = resolved
            }
            try {
                val json = BedrockAuthManager.toJson(authManager)
                accountsDir().resolve(finalFile)
                    .writeText(AuthUtils.gson.toJson(json))
                if (prevFile != null && prevFile != finalFile) {
                    runCatching { accountsDir().resolve(prevFile).delete() }
                }
                println("Successfully saved account: $resolved")
            } catch (e: Exception) {
                println("Failed to save account: ${e.message}")
                e.printStackTrace()
            }
        }
    }

    fun removeAccount(authManager: BedrockAuthManager) {
        val fileName = accountFiles.remove(authManager)
        displayNameCache.remove(authManager)
        Snapshot.withMutableSnapshot { _displayNames.remove(authManager) }
        _accounts.remove(authManager)

        coroutineScope.launch {
            try {
                var deleted = false
                if (fileName != null) {
                    deleted = accountsDir().resolve(fileName).delete() || deleted
                }

                val fallback = displayNameCache[authManager]
                    ?: runCatching {
                        authManager.minecraftCertificateChain.cached.identityDisplayName
                    }.getOrNull()
                if (fallback != null && fallback != "Unknown") {
                    deleted = accountsDir().resolve("$fallback.json").delete() || deleted
                }
                if (!deleted) {
                    println("removeAccount: no file found for account (expected $fileName)")
                }
            } catch (e: Exception) {
                println("removeAccount failed: ${e.message}")
            }
        }
    }

    fun selectAccount(authManager: BedrockAuthManager?) {
        selectedAccount = authManager

        RealmsManager.updateSession(authManager)

        coroutineScope.launch {
            runCatching {
                val selectedAccountFile = accountsDir().resolve("selectedAccount")
                if (authManager != null) {
                    val name = _displayNames[authManager]
                        ?: displayNameCache[authManager]
                        ?: resolveAuthoritativeName(authManager, null)
                    if (name != "Unknown" && name.isNotBlank()) {
                        selectedAccountFile.writeText(name)
                    }
                } else {
                    selectedAccountFile.delete()
                }
            }
        }
    }





    fun getDisplayName(authManager: BedrockAuthManager): String {
        return resolveAuthoritativeName(
            authManager,
            _displayNames[authManager] ?: displayNameCache[authManager]
        )
    }





    fun getCachedDisplayName(authManager: BedrockAuthManager): String {
        return _displayNames[authManager]
            ?: displayNameCache[authManager]
            ?: resolveCachedName(authManager, null)
    }


    fun displayNameOf(authManager: BedrockAuthManager): String {
        return _displayNames[authManager] ?: "Loading…"
    }

    private fun resolveCachedName(authManager: BedrockAuthManager, fallback: String?): String {
        displayNameCache[authManager]?.takeIf { it != "Unknown" }?.let { return it }
        _displayNames[authManager]?.takeIf { it != "Loading…" && it != "Unknown" }?.let { return it }
        return try {
            authManager.minecraftCertificateChain.cached.identityDisplayName
                .takeIf { !it.isNullOrBlank() && it != "Unknown" }
                ?.also { displayNameCache[authManager] = it }
                ?: fallback.takeIf { !it.isNullOrBlank() && it != "Unknown" }
                ?: "Loading…"
        } catch (e: Exception) {
            fallback.takeIf { !it.isNullOrBlank() && it != "Unknown" } ?: "Loading…"
        }
    }

    private fun resolveAuthoritativeName(authManager: BedrockAuthManager, fallback: String?): String {
        return try {
            authManager.minecraftCertificateChain.upToDate.identityDisplayName
                .takeIf { !it.isNullOrBlank() && it != "Unknown" }
                ?.also { displayNameCache[authManager] = it }
                ?: resolveCachedName(authManager, fallback)
        } catch (e: Exception) {
            resolveCachedName(authManager, fallback)
        }
    }

    private fun ensureDisplayName(authManager: BedrockAuthManager, fallbackFileName: String) {
        val current = _displayNames[authManager]
        if (current != null && current != "Loading…" && current != "Unknown") return
        coroutineScope.launch {
            val resolved = resolveAuthoritativeName(authManager, fallbackFileName)
            if (resolved == "Loading…" || resolved == "Unknown") return@launch
            val prevFile = accountFiles.put(authManager, "$resolved.json")
            withContext(Dispatchers.Main) {

                val now = _displayNames[authManager]
                if (now == null || now == "Loading…" || now == "Unknown" || now == fallbackFileName) {
                    displayNameCache[authManager] = resolved
                    _displayNames[authManager] = resolved
                }
            }

            if (prevFile != null && prevFile != "$resolved.json") {
                runCatching {
                    val dir = accountsDir()
                    val src = dir.resolve(prevFile)
                    val dst = dir.resolve("$resolved.json")
                    if (src.exists() && !dst.exists()) src.renameTo(dst)
                }
            }
        }
    }

    private fun fetchAccounts(): List<Pair<BedrockAuthManager, String>> {
        val dir = accountsDir()
        val listFiles = dir.listFiles() ?: emptyArray()
        val httpClient = MinecraftAuth.createHttpClient()

        val accounts = ArrayList<Pair<BedrockAuthManager, String>>()
        for (child in listFiles) {
            runCatching {
                if (child.isFile && child.extension == "json" && child.name != "Unknown.json") {
                    val fileBaseName = child.nameWithoutExtension
                    val account = BedrockAuthManager.fromJson(
                        httpClient,
                        CodecRegistry.CURRENT_VERSION,
                        JsonParser.parseString(child.readText()).asJsonObject
                    )
                    accounts.add(account to fileBaseName)
                    println("Loaded account file $fileBaseName")
                }
            }.onFailure {
                println("Failed to load account from ${child.name}: ${it.message}")
            }
        }

        runCatching { dir.resolve("Unknown.json").delete() }

        return accounts
    }

    private fun fetchSelectedDisplayName(): String? {
        val selectedAccountFile = accountsDir().resolve("selectedAccount")
        if (!selectedAccountFile.exists() || selectedAccountFile.isDirectory) {

            val legacy = legacyAccountsDir().resolve("selectedAccount")
            if (!legacy.exists() || legacy.isDirectory) return null
            return runCatching { legacy.readText().trim().ifEmpty { null } }.getOrNull()
                ?.takeIf { it != "Unknown" }
        }

        return runCatching { selectedAccountFile.readText().trim().ifEmpty { null } }.getOrNull()
            ?.takeIf { it != "Unknown" }
    }

    private fun startTokenRefreshScheduler() {
        coroutineScope.launch {
            while (true) {
                try {
                    refreshExpiredTokens()
                } catch (e: Exception) {
                    println("Error during token refresh: ${e.message}")
                    e.printStackTrace()
                }

                delay(TOKEN_REFRESH_INTERVAL_MS)
            }
        }
    }

    private fun refreshExpiredTokens() {
        if (_accounts.isEmpty()) {
            return
        }

        val accountsToRefresh = _accounts.filter { account ->
            shouldRefreshToken(account)
        }

        if (accountsToRefresh.isNotEmpty()) {
            println("Found ${accountsToRefresh.size} accounts that need token refresh")
        }

        accountsToRefresh.forEach { account ->
            try {
                val displayName = getDisplayName(account)
                println("Refreshing token for account: $displayName")

                account.minecraftCertificateChain.refresh()


                runCatching { account.minecraftMultiplayerToken.refresh() }
                    .onFailure { println("Multiplayer token refresh note for $displayName: ${it.message}") }
                runCatching { account.playFabToken.refresh() }
                    .onFailure { println("PlayFab token refresh note for $displayName: ${it.message}") }
                runCatching { account.minecraftSession.refresh() }
                    .onFailure { println("Minecraft session refresh note for $displayName: ${it.message}") }

                saveAccountToDisk(account)

                if (selectedAccount == account) {
                    RealmsManager.updateSession(account)
                }

                println("Successfully refreshed token for: $displayName")
            } catch (e: Exception) {
                println("Failed to refresh token for ${getCachedDisplayName(account)}: ${e.message}")
                e.printStackTrace()
            }
        }
    }

    private fun shouldRefreshToken(account: BedrockAuthManager): Boolean {
        val currentTime = System.currentTimeMillis()

        try {
            val msaToken = account.msaToken.cached
            if (msaToken.expireTimeMs - currentTime < TOKEN_REFRESH_THRESHOLD_MS) {
                return true
            }
        } catch (e: Exception) {
            return true
        }

        try {
            val certChain = account.minecraftCertificateChain.cached
            if (certChain.expireTimeMs - currentTime < TOKEN_REFRESH_THRESHOLD_MS) {
                return true
            }
        } catch (e: Exception) {
        }

        try {
            val playFabToken = account.playFabToken.cached
            if (playFabToken.expireTimeMs - currentTime < TOKEN_REFRESH_THRESHOLD_MS) {
                return true
            }
        } catch (e: Exception) {
        }



        try {
            if (!account.minecraftMultiplayerToken.hasValue()) return true
            val mp = account.minecraftMultiplayerToken.cached
            if (mp.expireTimeMs - currentTime < TOKEN_REFRESH_THRESHOLD_MS) {
                return true
            }
        } catch (e: Exception) {
            return true
        }

        try {
            if (!account.minecraftSession.hasValue()) return true
            val s = account.minecraftSession.cached
            if (s.expireTimeMs - currentTime < TOKEN_REFRESH_THRESHOLD_MS) {
                return true
            }
        } catch (e: Exception) {
        }

        return false
    }






    fun warmupSelectedAccount() {
        val account = selectedAccount ?: return
        coroutineScope.launch {
            try {
                val err = AuthUtils.warmupXboxAuth(account)
                if (err == null) {
                    saveAccountToDisk(account)
                    println("Auth warmup OK for ${getCachedDisplayName(account)}")
                } else {
                    println("Auth warmup failed for ${getCachedDisplayName(account)}: $err. Client can still retry login; relay stays bound.")
                }
            } catch (e: Exception) {
                println("Auth warmup error: ${e.message}")
            }
        }
    }

    private fun saveAccountToDisk(account: BedrockAuthManager) {
        val dir = accountsDir()

        try {
            val displayName = getDisplayName(account)
            if (displayName == "Unknown" || displayName == "Loading…" || displayName.isBlank()) {
                println("saveAccountToDisk skipped: display name not resolved yet")
                return
            }
            val fileName = "$displayName.json"
            val prevFile = accountFiles.put(account, fileName)
            val json = BedrockAuthManager.toJson(account)
            dir.resolve(fileName)
                .writeText(AuthUtils.gson.toJson(json))
            if (prevFile != null && prevFile != fileName) {
                runCatching { dir.resolve(prevFile).delete() }
            }
        } catch (e: Exception) {
            println("Failed to save account: ${e.message}")
            e.printStackTrace()
        }
    }
}
