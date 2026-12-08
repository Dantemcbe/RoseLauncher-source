package com.dantekt.roselauncher.overlay.gui.classic

import android.graphics.PixelFormat
import android.view.WindowManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.dantekt.roselauncher.game.config.ConfigManager
import com.dantekt.roselauncher.overlay.OverlayManager
import com.dantekt.roselauncher.overlay.OverlayWindow
import kotlinx.coroutines.delay









class CreateConfigOverlay(
    private val onCreated: () -> Unit = {}
) : OverlayWindow() {

    @Suppress("DEPRECATION")
    override val layoutParams by lazy {
        WindowManager.LayoutParams().apply {
            width = WindowManager.LayoutParams.MATCH_PARENT
            height = WindowManager.LayoutParams.MATCH_PARENT
            type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_DIM_BEHIND

            format = PixelFormat.TRANSLUCENT
            dimAmount = 0.5f
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
            windowAnimations = android.R.style.Animation_Dialog
        }
    }

    override val composeView by lazy {
        ComposeView(OverlayManager.currentContext!!).apply {
            isFocusable = true
            isFocusableInTouchMode = true
        }
    }

    private fun dismiss() {
        OverlayManager.dismissOverlayWindow(this)
    }

    @Composable
    override fun Content() {
        var name by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        val focusRequester = remember { FocusRequester() }
        val keyboard = LocalSoftwareKeyboardController.current
        val valid = ConfigManager.isValidName(name)

        LaunchedEffect(Unit) {
            runCatching { focusRequester.requestFocus() }
            delay(200)
            runCatching { keyboard?.show() }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { dismiss() },
            contentAlignment = Alignment.Center
        ) {
            ElevatedCard(
                modifier = Modifier
                    .padding(32.dp)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "New config",
                        style = MaterialTheme.typography.titleLarge
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            error = null
                        },
                        label = { Text("Name") },
                        singleLine = true,
                        isError = error != null || (name.isNotEmpty() && !valid),
                        supportingText = {
                            Text(error ?: "A-Z, 0-9, space, _ - · up to 32 chars")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { dismiss() }) {
                            Text("Cancel")
                        }
                        FilledTonalButton(
                            onClick = {
                                try {
                                    ConfigManager.createConfig(name)
                                    onCreated()
                                    dismiss()
                                } catch (e: IllegalArgumentException) {
                                    error = e.message
                                } catch (e: Exception) {
                                    error = e.message ?: "Failed"
                                }
                            },
                            enabled = valid
                        ) {
                            Text("Create")
                        }
                    }
                }
            }
        }
    }
}
