package com.dantekt.roselauncher.overlay.gui.rose

import android.os.Build
import com.dantekt.roselauncher.overlay.OverlayWindow
import android.view.WindowManager
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.dantekt.roselauncher.game.ModuleCategory
import com.dantekt.roselauncher.game.ModuleManager
import com.dantekt.roselauncher.ui.theme.RoseColors
import com.dantekt.roselauncher.util.translatedSelf

class RoseClickGUI : OverlayWindow() {

    override val layoutParams by lazy {
        WindowManager.LayoutParams().apply {
            width = WindowManager.LayoutParams.MATCH_PARENT
            height = WindowManager.LayoutParams.MATCH_PARENT
            type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
            format = android.graphics.PixelFormat.TRANSLUCENT

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alpha = 1.0f
                blurBehindRadius = 20
                setFitInsetsTypes(0)
                setFitInsetsSides(0)
            }
        }
    }

    @Composable
    override fun Content() {
        var selectedCategory by remember { mutableStateOf(ModuleCategory.Combat) }
        var isVisible by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            isVisible = true
        }


        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    RoseOverlayManager.dismissOverlayWindow(this@RoseClickGUI)
                }
        ) {

            AnimatedVisibility(
                visible = isVisible,
                enter = slideInHorizontally(
                    initialOffsetX = { -it },
                    animationSpec = tween(400, easing = FastOutSlowInEasing)
                ) + fadeIn(
                    animationSpec = tween(400, easing = FastOutSlowInEasing)
                ),
                exit = slideOutHorizontally(
                    targetOffsetX = { -it },
                    animationSpec = tween(300)
                ) + fadeOut(
                    animationSpec = tween(300)
                ),
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {

                    RoseCategorySidebar(
                        selectedCategory = selectedCategory,
                        onCategorySelected = { selectedCategory = it },
                        modifier = Modifier.zIndex(2f)
                    )


                    RoseModulePanel(
                        category = selectedCategory,
                        modifier = Modifier.zIndex(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun RoseCategorySidebar(
    selectedCategory: ModuleCategory,
    onCategorySelected: (ModuleCategory) -> Unit,
    modifier: Modifier = Modifier
) {

    val infiniteTransition = rememberInfiniteTransition(label = "sidebar_glow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    Box(
        modifier = modifier
            .width(180.dp)
            .fillMaxHeight()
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
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        RoseColors.Primary.copy(alpha = glowAlpha),
                        RoseColors.Secondary.copy(alpha = glowAlpha * 0.7f),
                        RoseColors.Accent.copy(alpha = glowAlpha * 0.5f)
                    )
                ),
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Rose",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Light,
                    color = RoseColors.Primary.copy(alpha = glowAlpha + 0.6f)
                )

                IconButton(
                    onClick = {
                        RoseOverlayManager.hide()
                    }
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close",
                        tint = RoseColors.OnSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            HorizontalDivider(
                color = RoseColors.Primary.copy(alpha = 0.3f),
                modifier = Modifier.padding(vertical = 8.dp)
            )


            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ModuleCategory.entries) { category ->
                    RoseCategoryButton(
                        category = category,
                        isSelected = category == selectedCategory,
                        onClick = { onCategorySelected(category) }
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))


            Text(
                text = "Enhanced Gaming",
                style = MaterialTheme.typography.bodySmall,
                color = RoseColors.OnSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun RoseCategoryButton(
    category: ModuleCategory,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val animatedBackgroundColor by animateColorAsState(
        targetValue = if (isSelected) {
            RoseColors.Primary.copy(alpha = 0.2f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(300),
        label = "category_bg"
    )

    val animatedBorderColor by animateColorAsState(
        targetValue = if (isSelected) {
            RoseColors.Primary.copy(alpha = 0.6f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(300),
        label = "category_border"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .background(
                color = animatedBackgroundColor,
                shape = RoundedCornerShape(12.dp)
            )
            .border(
                width = 1.dp,
                color = animatedBorderColor,
                shape = RoundedCornerShape(12.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        color = if (isSelected) RoseColors.Primary else RoseColors.OnSurfaceVariant,
                        shape = RoundedCornerShape(4.dp)
                    )
            )

            Text(
                text = category.displayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isSelected) RoseColors.Primary else RoseColors.OnSurface
            )
        }
    }
}

@Composable
private fun RoseModulePanel(
    category: ModuleCategory,
    modifier: Modifier = Modifier
) {
    val modules = remember(category) {
        ModuleManager.modules.filter { it.category == category }
    }

    Box(
        modifier = modifier
            .width(320.dp)
            .fillMaxHeight()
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
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        RoseColors.Secondary.copy(alpha = 0.4f),
                        RoseColors.Accent.copy(alpha = 0.3f)
                    )
                ),
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = category.displayName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = RoseColors.OnSurface
                )

                Badge(
                    containerColor = RoseColors.Primary.copy(alpha = 0.2f),
                    contentColor = RoseColors.Primary
                ) {
                    Text(
                        text = "${modules.size}",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            HorizontalDivider(color = RoseColors.OnSurface.copy(alpha = 0.1f))


            if (modules.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "No modules available",
                            style = MaterialTheme.typography.bodyLarge,
                            color = RoseColors.OnSurfaceVariant
                        )
                        Text(
                            text = "This category is empty",
                            style = MaterialTheme.typography.bodySmall,
                            color = RoseColors.OnSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(modules) { module ->
                        RoseModuleItem(
                            module = module,
                            onToggle = {
                                module.isEnabled = !module.isEnabled
                            },
                            onSettings = {
                                RoseOverlayManager.showModuleSettings(module)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoseModuleItem(
    module: com.dantekt.roselauncher.game.Module,
    onToggle: () -> Unit,
    onSettings: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }

    val animatedScale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "module_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                isPressed = true
                onToggle()
            }
            .animateContentSize()
            .graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
            }
            .background(
                brush = if (module.isEnabled) {
                    Brush.horizontalGradient(
                        colors = listOf(
                            RoseColors.Primary.copy(alpha = 0.1f),
                            RoseColors.Secondary.copy(alpha = 0.05f)
                        )
                    )
                } else {
                    Brush.horizontalGradient(
                        colors = listOf(
                            RoseColors.SurfaceVariant.copy(alpha = 0.3f),
                            Color.Transparent
                        )
                    )
                },
                shape = RoundedCornerShape(16.dp)
            )
            .border(
                width = 1.dp,
                color = if (module.isEnabled) {
                    RoseColors.Primary.copy(alpha = 0.4f)
                } else {
                    RoseColors.OnSurface.copy(alpha = 0.1f)
                },
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = module.name.translatedSelf,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (module.isEnabled) RoseColors.Primary else RoseColors.OnSurface
                )
                Text(
                    text = if (module.keyBind != 0) {
                        "KeyBind: ${com.dantekt.roselauncher.game.KeyBindManager.keyName(module.keyBind)}"
                    } else {
                        "Module configuration available"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = RoseColors.OnSurfaceVariant
                )
            }


            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                IconButton(
                    onClick = onSettings,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Module Settings",
                        tint = if (module.values.isNotEmpty())
                            RoseColors.Secondary.copy(alpha = 0.8f)
                        else
                            RoseColors.OnSurface.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }


                Box {
                    Switch(
                        checked = module.isEnabled,
                        onCheckedChange = { onToggle() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = RoseColors.Primary,
                            checkedTrackColor = RoseColors.Primary.copy(alpha = 0.5f),
                            uncheckedThumbColor = RoseColors.OnSurfaceVariant,
                            uncheckedTrackColor = RoseColors.OnSurfaceVariant.copy(alpha = 0.3f)
                        )
                    )


                    if (module.isEnabled) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            RoseColors.Primary.copy(alpha = 0.3f),
                                            Color.Transparent
                                        ),
                                        radius = 40f
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                )
                        )
                    }
                }
            }
        }
    }


    LaunchedEffect(isPressed) {
        if (isPressed) {
            kotlinx.coroutines.delay(100)
            isPressed = false
        }
    }
}
