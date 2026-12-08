package com.dantekt.roselauncher.overlay.gui.classic

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dantekt.roselauncher.game.config.ConfigManager
import com.dantekt.roselauncher.overlay.OverlayManager









@Composable
fun ConfigTabContent() {
    val context = LocalContext.current

    var configs by remember { mutableStateOf(ConfigManager.listConfigs()) }
    var active by remember { mutableStateOf(ConfigManager.getActiveName()) }
    var status by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        configs = ConfigManager.listConfigs()
        active = ConfigManager.getActiveName()
    }

    fun toast(message: String) {
        runCatching { Toast.makeText(context, message, Toast.LENGTH_SHORT).show() }
    }

    fun runOp(label: String, block: () -> Unit) {
        try {
            block()
            refresh()
            status = null
            toast(label)
        } catch (e: IllegalArgumentException) {
            status = e.message
        } catch (e: Exception) {
            status = e.message ?: "Failed"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Configs",
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            "Active: $active",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { runOp("Saved $active") { ConfigManager.saveConfig(active) } },
                modifier = Modifier.weight(1f)
            ) {
                Text("Save")
            }
            FilledTonalButton(
                onClick = {
                    OverlayManager.showOverlayWindow(
                        CreateConfigOverlay(onCreated = {
                            refresh()
                            toast("Config created")
                        })
                    )
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("New")
            }
        }

        status?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(configs, key = { it }) { name ->
                val isActive = name == active
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isActive) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                name,
                                style = MaterialTheme.typography.titleSmall
                            )
                            if (isActive) {
                                Text(
                                    "active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (!isActive) {
                            TextButton(onClick = { runOp("Loaded $name") { ConfigManager.loadConfig(name) } }) {
                                Text("Load")
                            }
                            TextButton(
                                onClick = { runOp("Deleted $name") { ConfigManager.deleteConfig(name) } },
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Text("Del")
                            }
                        }
                    }
                }
            }
        }
    }
}
