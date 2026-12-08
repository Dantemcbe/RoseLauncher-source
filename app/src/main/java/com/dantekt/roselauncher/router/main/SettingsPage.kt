package com.dantekt.roselauncher.router.main

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import com.dantekt.roselauncher.ui.component.RoseGlassCard
import com.dantekt.roselauncher.ui.theme.RoseColors
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import com.dantekt.roselauncher.util.LocalSnackbarHostState
import com.dantekt.roselauncher.util.KeepImmersive
import com.dantekt.roselauncher.util.SnackbarHostStateScope
import androidx.core.content.edit
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import com.dantekt.roselauncher.R
import com.dantekt.roselauncher.overlay.OverlayManager

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.rememberCoroutineScope
import com.dantekt.roselauncher.game.ModuleManager
import com.dantekt.roselauncher.game.config.ConfigManager
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.shape.CircleShape
import com.dantekt.roselauncher.overlay.GUITheme
import com.dantekt.roselauncher.overlay.gui.rose.RoseOverlayManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPageContent() {
    SnackbarHostStateScope {
        val context = LocalContext.current
        val snackbarHostState = LocalSnackbarHostState.current
        val coroutineScope = rememberCoroutineScope()

        val sharedPreferences = remember {
            context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        }

        var showOpacityDialog by remember { mutableStateOf(false) }
        var showColumnsDialog by remember { mutableStateOf(false) }
        var showColorPickerDialog by remember { mutableStateOf(false) }
        var showGUIDialog by remember { mutableStateOf(false) }


        var selectedGUITheme by remember {
            mutableStateOf(
                try {
                    val stored = sharedPreferences.getString("gui_theme", "CLASSIC") ?: "CLASSIC"
                    val parsed = GUITheme.valueOf(stored)
                    if (parsed != GUITheme.CLASSIC) {
                        sharedPreferences.edit { putString("gui_theme", "CLASSIC") }
                        GUITheme.CLASSIC
                    } else {
                        parsed
                    }
                } catch (e: Exception) {
                    GUITheme.CLASSIC
                }
            )
        }
        var selectedBorderColor by remember {
            mutableStateOf(
                Color(sharedPreferences.getInt("overlay_border_color", Color.Cyan.toArgb()))
            )
        }

        var columnCount by remember {
            mutableStateOf(sharedPreferences.getInt("module_columns", 2))
        }

        var overlayOpacity by remember {
            mutableStateOf(sharedPreferences.getFloat("overlay_opacity", 1f))
        }
        var shortcutOpacity by remember {
            mutableStateOf(sharedPreferences.getFloat("shortcut_opacity", 1f))
        }

        val iconPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri ->
            uri?.let { selectedUri ->
                try {
                    context.contentResolver.openInputStream(selectedUri)?.use { input ->
                        val options = BitmapFactory.Options().apply {
                            inScaled = false
                        }
                        val bitmap = BitmapFactory.decodeStream(input, null, options)
                        val iconFile = File(context.filesDir, "custom_overlay_icon.png")
                        if (bitmap != null) {
                            FileOutputStream(iconFile).use { out ->
                                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                            }
                        }

                        sharedPreferences.edit {
                            putString("overlay_icon_path", iconFile.absolutePath)
                        }

                        OverlayManager.updateOverlayIcon()
                        RoseOverlayManager.updateOverlayIcon()
                    }
                } catch (e: Exception) {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Failed to set custom icon")
                    }
                }
            }
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            stringResource(R.string.settings),
                            style = MaterialTheme.typography.headlineMedium,
                            color = RoseColors.OnSurface
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = RoseColors.Background,
                        titleContentColor = RoseColors.OnSurface
                    )
                )
            },
            bottomBar = {
                SnackbarHost(
                    LocalSnackbarHostState.current,
                    modifier = Modifier.animateContentSize()
                )
            },
            containerColor = RoseColors.Background
        ) { padding ->
            Column(
                Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {

                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    onClick = { showOpacityDialog = true }
                ) {
                    Row(
                        Modifier.padding(15.dp),
                        horizontalArrangement = Arrangement.spacedBy(15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Opacity,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.overlay_opacity_settings),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                stringResource(R.string.overlay_opacity_description),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .scale(0.8f)
                                .size(20.dp)
                        )
                    }
                }


                RoseGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    glowColor = RoseColors.Secondary,
                    glowIntensity = 0.3f,
                    onClick = { showGUIDialog = true }
                ) {
                    Row(
                        Modifier.padding(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = RoseColors.Secondary,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                "GUI Theme",
                                style = MaterialTheme.typography.titleMedium,
                                color = RoseColors.OnSurface
                            )
                            Text(
                                "Classic overlay theme",
                                style = MaterialTheme.typography.bodySmall,
                                color = RoseColors.OnSurfaceVariant
                            )
                        }
                        Text(
                            text = "Classic",
                            style = MaterialTheme.typography.bodyMedium,
                            color = RoseColors.Secondary
                        )
                    }
                }




                var hwKeyCapture by remember { mutableStateOf(OverlayManager.isHwKeyCaptureEnabled()) }
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    onClick = {
                        hwKeyCapture = !hwKeyCapture
                        OverlayManager.setHwKeyCaptureEnabled(hwKeyCapture)
                    }
                ) {
                    Row(
                        Modifier.padding(15.dp),
                        horizontalArrangement = Arrangement.spacedBy(15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Hardware keybinds in game",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                "Capture BT/USB keys for module toggles while playing. May block chat keyboard.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = hwKeyCapture,
                            onCheckedChange = {
                                hwKeyCapture = it
                                OverlayManager.setHwKeyCaptureEnabled(it)
                            }
                        )
                    }
                }


                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        onClick = { showColumnsDialog = true }
                    ) {
                        Row(
                            Modifier.padding(15.dp),
                            horizontalArrangement = Arrangement.spacedBy(15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.ViewColumn,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Module Layout",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    "Adjust number of module columns (${columnCount} columns)",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Icon(
                                Icons.Rounded.Settings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .scale(0.8f)
                                    .size(20.dp)
                            )
                        }
                    }


                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    onClick = { iconPickerLauncher.launch("image/*") }
                ) {
                    Row(
                        Modifier.padding(15.dp),
                        horizontalArrangement = Arrangement.spacedBy(15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Image,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.overlay_icon),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                stringResource(R.string.overlay_icon_description),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }


                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    onClick = { showColorPickerDialog = true }
                ) {
                    Row(
                        Modifier.padding(15.dp),
                        horizontalArrangement = Arrangement.spacedBy(15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(selectedBorderColor, CircleShape)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.overlay_border_color),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                stringResource(R.string.overlay_border_color_description),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                var showFileNameDialog by remember { mutableStateOf(false) }
                var showCreateDialog by remember { mutableStateOf(false) }
                var configFileName by remember { mutableStateOf("") }
                var newConfigName by remember { mutableStateOf("") }
                var configList by remember { mutableStateOf(ConfigManager.listConfigs()) }
                var activeConfig by remember { mutableStateOf(ConfigManager.getActiveName()) }

                fun refreshConfigs() {
                    configList = ConfigManager.listConfigs()
                    activeConfig = ConfigManager.getActiveName()
                }

                val filePickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.GetContent()
                ) { uri ->
                    uri?.let {
                        if (ModuleManager.importConfigFromFile(context, it)) {
                            refreshConfigs()
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Config imported successfully")
                            }
                        } else {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Failed to import config")
                            }
                        }
                    }
                }

                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.SaveAlt,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Config Management",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    "Active: $activeConfig — modules, shortcuts, layout",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        configList.forEach { name ->
                            val isActive = name == activeConfig
                            OutlinedCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            name,
                                            style = MaterialTheme.typography.bodyMedium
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
                                        TextButton(
                                            onClick = {
                                                runCatching { ConfigManager.loadConfig(name) }
                                                    .onSuccess {
                                                        refreshConfigs()
                                                        coroutineScope.launch {
                                                            snackbarHostState.showSnackbar("Loaded $name")
                                                        }
                                                    }
                                                    .onFailure {
                                                        coroutineScope.launch {
                                                            snackbarHostState.showSnackbar(it.message ?: "Failed to load")
                                                        }
                                                    }
                                            }
                                        ) {
                                            Text("Load")
                                        }
                                        TextButton(
                                            onClick = {
                                                runCatching { ConfigManager.deleteConfig(name) }
                                                    .onSuccess {
                                                        refreshConfigs()
                                                        coroutineScope.launch {
                                                            snackbarHostState.showSnackbar("Deleted $name")
                                                        }
                                                    }
                                                    .onFailure {
                                                        coroutineScope.launch {
                                                            snackbarHostState.showSnackbar(it.message ?: "Failed to delete")
                                                        }
                                                    }
                                            }
                                        ) {
                                            Text("Delete")
                                        }
                                    } else {
                                        TextButton(
                                            onClick = {
                                                ConfigManager.saveActive()
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar("Saved $name")
                                                }
                                            }
                                        ) {
                                            Text("Save")
                                        }
                                    }
                                }
                            }
                        }

                        FilledTonalButton(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("New Config")
                        }

                        FilledTonalButton(
                            onClick = { filePickerLauncher.launch("application/json") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Rounded.Upload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Import Config")
                        }

                        FilledTonalButton(
                            onClick = { showFileNameDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Rounded.SaveAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Export Config")
                        }
                    }
                }

                if (showCreateDialog) {
                    BasicAlertDialog(
                        onDismissRequest = {
                            showCreateDialog = false
                            newConfigName = ""
                        },
                        modifier = Modifier.padding(24.dp)
                    ) {
                        KeepImmersive()
                        Surface(
                            shape = AlertDialogDefaults.shape,
                            tonalElevation = AlertDialogDefaults.TonalElevation
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    "New Configuration",
                                    style = MaterialTheme.typography.headlineSmall
                                )

                                OutlinedTextField(
                                    value = newConfigName,
                                    onValueChange = { newConfigName = it },
                                    label = { Text("Configuration Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    supportingText = { Text("Current modules, shortcuts and layout are saved into it") }
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = {
                                            showCreateDialog = false
                                            newConfigName = ""
                                        }
                                    ) {
                                        Text("Cancel")
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    FilledTonalButton(
                                        onClick = {
                                            runCatching { ConfigManager.createConfig(newConfigName) }
                                                .onSuccess {
                                                    refreshConfigs()
                                                    coroutineScope.launch {
                                                        snackbarHostState.showSnackbar("Created ${newConfigName.trim()}")
                                                    }
                                                }
                                                .onFailure {
                                                    coroutineScope.launch {
                                                        snackbarHostState.showSnackbar(it.message ?: "Failed to create")
                                                    }
                                                }
                                            showCreateDialog = false
                                            newConfigName = ""
                                        },
                                        enabled = ConfigManager.isValidName(newConfigName) &&
                                            ConfigManager.sanitizeName(newConfigName) !in configList
                                    ) {
                                        Text("Create")
                                    }
                                }
                            }
                        }
                    }
                }

                if (showFileNameDialog) {
                    BasicAlertDialog(
                        onDismissRequest = {
                            showFileNameDialog = false
                            configFileName = ""
                        },
                        modifier = Modifier.padding(24.dp)
                    ) {
                        KeepImmersive()
                        Surface(
                            shape = AlertDialogDefaults.shape,
                            tonalElevation = AlertDialogDefaults.TonalElevation
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    "Save Configuration",
                                    style = MaterialTheme.typography.headlineSmall
                                )

                                OutlinedTextField(
                                    value = configFileName,
                                    onValueChange = { configFileName = it },
                                    label = { Text("Configuration Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    supportingText = { Text("The config will be saved as '$configFileName.json'") }
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = {
                                            showFileNameDialog = false
                                            configFileName = ""
                                        }
                                    ) {
                                        Text("Cancel")
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    FilledTonalButton(
                                        onClick = {
                                            if (configFileName.isNotBlank()) {
                                                if (ModuleManager.exportConfigToFile(context, configFileName)) {
                                                    coroutineScope.launch {
                                                        snackbarHostState.showSnackbar("Configuration saved successfully")
                                                    }
                                                } else {
                                                    coroutineScope.launch {
                                                        snackbarHostState.showSnackbar("Failed to save configuration")
                                                    }
                                                }
                                            }
                                            showFileNameDialog = false
                                            configFileName = ""
                                        },
                                        enabled = configFileName.isNotBlank()
                                    ) {
                                        Text("Save")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }


        if (showOpacityDialog) {
            BasicAlertDialog(
                onDismissRequest = { showOpacityDialog = false },
                modifier = Modifier.padding(vertical = 24.dp)
            ) {
                KeepImmersive()
                        Surface(
                    shape = AlertDialogDefaults.shape,
                    tonalElevation = AlertDialogDefaults.TonalElevation
                ) {
                    Column(
                        Modifier
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            stringResource(R.string.overlay_opacity_settings),
                            modifier = Modifier.align(Alignment.Start),
                            style = MaterialTheme.typography.headlineSmall
                        )

                        Column(
                            verticalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            Column {
                                Text(
                                    stringResource(R.string.overlay_opacity),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Slider(
                                    value = overlayOpacity,
                                    onValueChange = { value ->
                                        overlayOpacity = value
                                        sharedPreferences.edit {
                                            putFloat("overlay_opacity", value)
                                        }
                                        OverlayManager.currentContext?.let {
                                            OverlayManager.updateOverlayOpacity(value)
                                        }
                                        RoseOverlayManager.updateOverlayOpacity(value)
                                    },
                                    valueRange = 0.0f..1f
                                )
                            }

                            Column {
                                Text(
                                    stringResource(R.string.shortcut_opacity),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Slider(
                                    value = shortcutOpacity,
                                    onValueChange = { value ->
                                        shortcutOpacity = value
                                        sharedPreferences.edit {
                                            putFloat("shortcut_opacity", value)
                                        }
                                        OverlayManager.currentContext?.let {
                                            OverlayManager.updateShortcutOpacity(value)
                                        }
                                        RoseOverlayManager.updateShortcutOpacity(value)
                                    },
                                    valueRange = 0.0f..1f
                                )
                            }
                        }
                    }
                }
            }
        }


        if (showColumnsDialog) {
            BasicAlertDialog(
                onDismissRequest = { showColumnsDialog = false },
                modifier = Modifier.padding(vertical = 24.dp)
            ) {
                KeepImmersive()
                        Surface(
                    shape = AlertDialogDefaults.shape,
                    tonalElevation = AlertDialogDefaults.TonalElevation
                ) {
                    Column(
                        Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            "Module Layout Settings",
                            modifier = Modifier.align(Alignment.Start),
                            style = MaterialTheme.typography.headlineSmall
                        )

                        Column {
                            Text(
                                "Number of Columns",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Slider(
                                value = columnCount.toFloat(),
                                onValueChange = { value ->
                                    val newCount = value.toInt()
                                    columnCount = newCount
                                    sharedPreferences.edit {
                                        putInt("module_columns", newCount)
                                    }
                                },
                                valueRange = 1f..3f,
                                steps = 1
                            )
                            Text(
                                "${columnCount.toInt()} columns",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }


        if (showColorPickerDialog) {
            BasicAlertDialog(
                onDismissRequest = { showColorPickerDialog = false },
                modifier = Modifier.padding(vertical = 24.dp)
            ) {
                KeepImmersive()
                        Surface(
                    shape = AlertDialogDefaults.shape,
                    tonalElevation = AlertDialogDefaults.TonalElevation
                ) {
                    Column(
                        Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            stringResource(R.string.overlay_border_color),
                            style = MaterialTheme.typography.headlineSmall
                        )


                        LazyVerticalGrid(
                            columns = GridCells.Fixed(5),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val colors = listOf(
                                Color.Cyan, Color.Red, Color.Green, Color.Blue,
                                Color.Yellow, Color.Magenta, Color.White,
                                Color.Gray, Color.DarkGray, Color.LightGray
                            )

                            items(colors.size) { index ->
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(colors[index], CircleShape)
                                        .border(
                                            width = if (selectedBorderColor == colors[index]) 2.dp else 1.dp,
                                            color = if (selectedBorderColor == colors[index])
                                                MaterialTheme.colorScheme.primary
                                            else
                                                Color.Gray,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            selectedBorderColor = colors[index]
                                            sharedPreferences.edit {
                                                putInt("overlay_border_color", colors[index].toArgb())
                                            }
                                            OverlayManager.updateOverlayBorder()
                                            RoseOverlayManager.updateOverlayBorder()
                                            showColorPickerDialog = false
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }


        if (showGUIDialog) {
            AlertDialog(
                onDismissRequest = { showGUIDialog = false },
                title = {
                    Text(
                        "Select GUI Theme",
                        style = MaterialTheme.typography.headlineSmall,
                        color = RoseColors.OnSurface
                    )
                },
                text = {
                    KeepImmersive()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 400.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Classic theme is used for the overlay:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = RoseColors.OnSurfaceVariant
                        )


                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = if (selectedGUITheme == GUITheme.CLASSIC)
                                    RoseColors.Primary.copy(alpha = 0.1f)
                                else
                                    MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedGUITheme = GUITheme.CLASSIC
                                        sharedPreferences.edit {
                                            putString("gui_theme", "CLASSIC")
                                        }
                                        OverlayManager.refreshTheme()
                                        showGUIDialog = false
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RadioButton(
                                    selected = selectedGUITheme == GUITheme.CLASSIC,
                                    onClick = null,
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = RoseColors.Primary
                                    )
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Classic Theme",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = RoseColors.OnSurface
                                    )
                                    Text(
                                        "Original overlay design",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RoseColors.OnSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { showGUIDialog = false }
                    ) {
                        Text(
                            "Close",
                            color = RoseColors.Primary
                        )
                    }
                },
                containerColor = RoseColors.Surface,
                titleContentColor = RoseColors.OnSurface,
                textContentColor = RoseColors.OnSurface
            )
        }
    }
}
