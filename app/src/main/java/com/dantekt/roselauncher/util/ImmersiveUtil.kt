package com.dantekt.roselauncher.util

import android.view.ViewTreeObserver
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat









fun Window?.hideSystemBars() {
    if (this == null) return
    WindowCompat.setDecorFitsSystemWindows(this, false)
    WindowCompat.getInsetsController(this, decorView).apply {
        hide(WindowInsetsCompat.Type.systemBars())
        systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }
}







@Composable
fun KeepImmersive() {
    val dialogWindow = getDialogWindow()
    val view = LocalView.current
    SideEffect { dialogWindow.hideSystemBars() }
    DisposableEffect(view, dialogWindow) {
        val listener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            if (hasFocus) dialogWindow.hideSystemBars()
        }
        view.viewTreeObserver.addOnWindowFocusChangeListener(listener)
        onDispose {
            runCatching {
                view.viewTreeObserver.removeOnWindowFocusChangeListener(listener)
            }
        }
    }
}
