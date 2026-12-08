package com.dantekt.roselauncher.overlay.gui.rose

import android.view.WindowManager
import com.dantekt.roselauncher.overlay.OverlayWindow
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dantekt.roselauncher.game.*
import com.dantekt.roselauncher.overlay.gui.common.KeyBindRow
import com.dantekt.roselauncher.ui.theme.RoseColors
import com.dantekt.roselauncher.util.translatedSelf

class RoseModuleSettingsOverlay(
    private val module: Module
) : OverlayWindow() {

    override val layoutParams: WindowManager.LayoutParams by lazy {
        WindowManager.LayoutParams().apply {
            type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
            width = WindowManager.LayoutParams.MATCH_PARENT
            height = WindowManager.LayoutParams.MATCH_PARENT
            format = android.graphics.PixelFormat.TRANSLUCENT
        }
    }

    @Composable
    override fun Content() {
        var isVisible by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            isVisible = true
        }


        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures {
                        RoseOverlayManager.dismissOverlayWindow(this@RoseModuleSettingsOverlay)
                    }
                }
        ) {

            AnimatedVisibility(
                visible = isVisible,
                enter = fadeIn(animationSpec = tween(400)) + scaleIn(
                    initialScale = 0.9f,
                    animationSpec = tween(400)
                ),
                exit = fadeOut(animationSpec = tween(300)) + scaleOut(
                    targetScale = 0.9f,
                    animationSpec = tween(300)
                ),
                modifier = Modifier.align(Alignment.Center)
            ) {
                RoseSettingsPanel(
                    module = module,
                    onDismiss = {
                        RoseOverlayManager.dismissOverlayWindow(this@RoseModuleSettingsOverlay)
                    }
                )
            }
        }
    }
}

@Composable
private fun RoseSettingsPanel(
    module: Module,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(480.dp)
            .heightIn(max = 320.dp)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        RoseColors.Surface.copy(alpha = 0.95f),
                        RoseColors.SurfaceVariant.copy(alpha = 0.9f)
                    )
                ),
                shape = RoundedCornerShape(20.dp)
            )
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        RoseColors.Primary.copy(alpha = 0.6f),
                        RoseColors.Secondary.copy(alpha = 0.4f),
                        RoseColors.Accent.copy(alpha = 0.3f)
                    )
                ),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {                             }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            RoseSettingsHeader(
                module = module,
                onDismiss = onDismiss
            )


            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                RoseColors.Primary.copy(alpha = 0.5f),
                                Color.Transparent
                            )
                        )
                    )
            )

            if (module.values.isEmpty()) {
                RoseKeyBindCard(module = module)
                RoseEmptyState()
            } else {
                RoseKeyBindCard(module = module)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(4.dp)
                ) {
                    items(module.values) { value ->
                        RoseConfigurationItem(value = value)
                    }
                }
            }
        }
    }
}

@Composable
private fun RoseSettingsHeader(
    module: Module,
    onDismiss: () -> Unit
) {
    var isShortcutEnabled by remember { mutableStateOf(module.isShortcutDisplayed) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = module.name.translatedSelf,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Light,
                color = RoseColors.Primary
            )
            Text(
                text = module.category.displayName,
                style = MaterialTheme.typography.bodyLarge,
                color = RoseColors.OnSurfaceVariant
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Shortcut",
                    style = TextStyle(
                        brush = if (isShortcutEnabled) {
                            Brush.linearGradient(
                                colors = listOf(
                                    RoseColors.Secondary,
                                    RoseColors.Primary
                                )
                            )
                        } else {
                            null
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    ),
                    color = if (!isShortcutEnabled) RoseColors.OnSurfaceVariant else Color.Unspecified
                )

                Switch(
                    checked = isShortcutEnabled,
                    onCheckedChange = { enabled ->
                        isShortcutEnabled = enabled
                        module.isShortcutDisplayed = enabled
                        RoseOverlayManager.updateShortcuts()
                    },
                    modifier = Modifier.size(width = 36.dp, height = 20.dp),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = RoseColors.Secondary,
                        checkedTrackColor = RoseColors.Secondary.copy(alpha = 0.5f),
                        uncheckedThumbColor = RoseColors.OnSurfaceVariant,
                        uncheckedTrackColor = RoseColors.OnSurfaceVariant.copy(alpha = 0.3f)
                    )
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Close",
                    tint = RoseColors.OnSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun RoseKeyBindCard(module: Module) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        RoseColors.SurfaceVariant.copy(alpha = 0.4f),
                        RoseColors.Surface.copy(alpha = 0.2f)
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .border(
                width = 1.dp,
                color = RoseColors.Primary.copy(alpha = 0.2f),
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "KeyBind",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = RoseColors.Primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            KeyBindRow(
                module = module,
                label = "Toggle key",
                labelColor = RoseColors.OnSurface,
                bindTextColor = RoseColors.Secondary
            )
        }
    }
}

@Composable
private fun RoseEmptyState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "No Configuration Options",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Light,
                color = RoseColors.OnSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Text(
                text = "This module doesn't have any configurable settings",
                style = MaterialTheme.typography.bodyMedium,
                color = RoseColors.OnSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun RoseConfigurationItem(value: Value<*>) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        RoseColors.SurfaceVariant.copy(alpha = 0.4f),
                        RoseColors.Surface.copy(alpha = 0.2f)
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .border(
                width = 1.dp,
                color = RoseColors.Primary.copy(alpha = 0.2f),
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Text(
                text = value.name.translatedSelf,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = RoseColors.Primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )


            when (value) {
                is BoolValue -> {
                    RoseBooleanConfiguration(value)
                }
                is FloatValue -> {
                    RoseFloatConfiguration(value)
                }
                is IntValue -> {
                    RoseIntConfiguration(value)
                }
                is ListValue -> {
                    RoseListConfiguration(value)
                }
                else -> {
                    Text(
                        text = "Unsupported type",
                        style = MaterialTheme.typography.bodySmall,
                        color = RoseColors.OnSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

@Composable
private fun RoseBooleanConfiguration(value: BoolValue) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (value.value) "ENABLED" else "DISABLED",
            style = MaterialTheme.typography.bodyMedium,
            color = if (value.value) RoseColors.Secondary else RoseColors.OnSurfaceVariant,
            fontWeight = FontWeight.Medium
        )

        Switch(
            checked = value.value,
            onCheckedChange = { value.value = it },
            colors = SwitchDefaults.colors(
                checkedThumbColor = RoseColors.Secondary,
                checkedTrackColor = RoseColors.Secondary.copy(alpha = 0.5f),
                uncheckedThumbColor = RoseColors.OnSurfaceVariant,
                uncheckedTrackColor = RoseColors.OnSurfaceVariant.copy(alpha = 0.3f)
            )
        )
    }
}

@Composable
private fun RoseFloatConfiguration(value: FloatValue) {
    var sliderValue by remember(value.value) { mutableFloatStateOf(value.value) }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "%.2f".format(sliderValue),
            style = MaterialTheme.typography.bodyMedium,
            color = RoseColors.Secondary,
            fontWeight = FontWeight.Medium
        )

        Slider(
            value = sliderValue,
            onValueChange = { sliderValue = it },
            onValueChangeFinished = { value.value = sliderValue },
            valueRange = value.range,
            colors = SliderDefaults.colors(
                thumbColor = RoseColors.Secondary,
                activeTrackColor = RoseColors.Secondary,
                inactiveTrackColor = RoseColors.OnSurfaceVariant.copy(alpha = 0.3f)
            ),
            modifier = Modifier.height(32.dp)
        )
    }
}

@Composable
private fun RoseIntConfiguration(value: IntValue) {
    var sliderValue by remember(value.value) { mutableIntStateOf(value.value) }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = sliderValue.toString(),
            style = MaterialTheme.typography.bodyMedium,
            color = RoseColors.Secondary,
            fontWeight = FontWeight.Medium
        )

        Slider(
            value = sliderValue.toFloat(),
            onValueChange = { sliderValue = it.toInt() },
            onValueChangeFinished = { value.value = sliderValue },
            valueRange = value.range.start.toFloat()..value.range.endInclusive.toFloat(),
            steps = if (value.range.endInclusive - value.range.start > 1) value.range.endInclusive - value.range.start - 1 else 0,
            colors = SliderDefaults.colors(
                thumbColor = RoseColors.Secondary,
                activeTrackColor = RoseColors.Secondary,
                inactiveTrackColor = RoseColors.OnSurfaceVariant.copy(alpha = 0.3f)
            ),
            modifier = Modifier.height(32.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoseListConfiguration(value: ListValue) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = value.value.name,
            onValueChange = { },
            readOnly = true,
            placeholder = {
                Text(
                    "Select option...",
                    color = RoseColors.OnSurfaceVariant.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RoseColors.Secondary,
                unfocusedBorderColor = RoseColors.OnSurfaceVariant.copy(alpha = 0.3f),
                cursorColor = RoseColors.Secondary,
                focusedTextColor = RoseColors.OnSurface,
                unfocusedTextColor = RoseColors.OnSurface
            ),
            shape = RoundedCornerShape(8.dp),
            textStyle = MaterialTheme.typography.bodyMedium,
            singleLine = true,
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            RoseColors.Surface.copy(alpha = 0.95f),
                            RoseColors.SurfaceVariant.copy(alpha = 0.9f)
                        )
                    )
                )
        ) {
            value.listItems.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option.name,
                            color = if (option == value.value) RoseColors.Secondary else RoseColors.OnSurface,
                            fontWeight = if (option == value.value) FontWeight.Bold else FontWeight.Normal,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    onClick = {
                        expanded = false
                        if (option != value.value) {
                            value.value = option
                        }
                    }
                )
            }
        }
    }
}
