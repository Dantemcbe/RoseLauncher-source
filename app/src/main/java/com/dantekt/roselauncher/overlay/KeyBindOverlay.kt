package com.dantekt.roselauncher.overlay

import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.input.key.KeyEventType.Companion.KeyDown
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.dantekt.roselauncher.game.KeyBindManager












class KeyBindOverlay : OverlayWindow() {

    override val layoutParams by lazy {
        WindowManager.LayoutParams().apply {
            width = 1
            height = 1
            gravity = Gravity.START or Gravity.TOP
            x = 0
            y = 0
            type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            flags = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH

            format = PixelFormat.TRANSLUCENT

            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {


                fitInsetsTypes =
                    WindowInsets.Type.navigationBars() or WindowInsets.Type.displayCutout()
            }
        }
    }

    override val composeView by lazy {
        ComposeView(OverlayManager.currentContext!!).apply {
            isFocusable = true
            isFocusableInTouchMode = true
        }
    }

    @Composable
    override fun Content() {
        val focusRequester = remember { FocusRequester() }
        val view = LocalView.current
        Box(
            modifier = Modifier
                .size(1.dp)
                .focusRequester(focusRequester)
                .focusTarget()
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyDown) {
                        val native = event.nativeKeyEvent
                        KeyBindManager.handleKeyDown(native.keyCode, native.repeatCount)
                    } else {
                        false
                    }
                }
        )
        LaunchedEffect(Unit) {



            view.isFocusable = true
            view.isFocusableInTouchMode = true
            runCatching { focusRequester.requestFocus() }
            runCatching { view.requestFocus() }
        }
    }
}
