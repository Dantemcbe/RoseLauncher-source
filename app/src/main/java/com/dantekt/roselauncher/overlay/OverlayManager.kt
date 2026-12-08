package com.dantekt.roselauncher.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.view.WindowManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.platform.compositionContext
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner

import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.dantekt.roselauncher.application.AppContext
import com.dantekt.roselauncher.game.Module
import com.dantekt.roselauncher.game.KeyBindManager
import com.dantekt.roselauncher.game.ModuleManager
import com.dantekt.roselauncher.ui.theme.RoseLauncherTheme
import com.dantekt.roselauncher.overlay.gui.classic.OverlayButton
import com.dantekt.roselauncher.overlay.gui.classic.OverlayShortcutButton
import com.dantekt.roselauncher.overlay.gui.clickgui.ClickGUIButton
import com.dantekt.roselauncher.overlay.gui.clickgui.ClickGUIOverlay
import com.dantekt.roselauncher.overlay.gui.clickgui.ClickGUIShortcutButton
import com.dantekt.roselauncher.overlay.gui.rose.RoseOverlayButton
import com.dantekt.roselauncher.overlay.gui.rose.RoseOverlayManager
import com.dantekt.roselauncher.overlay.gui.rose.RoseShortcutButton
import kotlinx.coroutines.launch

@SuppressLint("StaticFieldLeak")
@Suppress("MemberVisibilityCanBePrivate")
object OverlayManager {

    private val overlayWindows = ArrayList<OverlayWindow>()

    var currentContext: Context? = null
        private set

    var isShowing = false
        private set

    private var currentOverlayButton: OverlayWindow? = null
    private var currentClickGUI: OverlayWindow? = null
    private var currentClickGUIOverlay: OverlayWindow? = null
    private val clickGUIShortcutButtons = mutableMapOf<Module, ClickGUIShortcutButton>()
    private var keyBindOverlay: KeyBindOverlay? = null





    @Volatile
    private var launcherForeground = true

    val isKeyCaptureActive: Boolean
        get() = keyBindOverlay?.composeView?.isAttachedToWindow == true

    fun setLauncherForeground(foreground: Boolean) {
        launcherForeground = foreground
        refreshKeyBindOverlay()
    }

    fun isHwKeyCaptureEnabled(): Boolean {
        return runCatching {
            AppContext.instance.getSharedPreferences("settings", Context.MODE_PRIVATE)
                .getBoolean("hw_key_capture", false)
        }.getOrNull() ?: false
    }

    fun setHwKeyCaptureEnabled(enabled: Boolean) {
        runCatching {
            AppContext.instance.getSharedPreferences("settings", Context.MODE_PRIVATE)
                .edit().putBoolean("hw_key_capture", enabled).apply()
        }
        refreshKeyBindOverlay()
    }











    fun refreshKeyBindOverlay() {
        val context = currentContext ?: return
        if (!isShowing) return
        val overlay = keyBindOverlay ?: return
        val wantAttached = KeyBindManager.listeningModule != null ||
            (!launcherForeground && isHwKeyCaptureEnabled())
        try {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val attached = overlay.composeView.isAttachedToWindow
            if (wantAttached) {
                overlay.layoutParams.flags =
                    overlay.layoutParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
                if (!attached) {
                    showOverlayWindow(context, overlay)
                } else {
                    wm.updateViewLayout(overlay.composeView, overlay.layoutParams)
                    overlay.composeView.post {
                        runCatching { overlay.composeView.requestFocus() }
                    }
                }
            } else {
                if (attached) {
                    runCatching { overlay.composeView.clearFocus() }
                    runCatching { wm.removeView(overlay.composeView) }
                }
                overlay.layoutParams.flags =
                    overlay.layoutParams.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            }
        } catch (_: Exception) {
        }
    }

    private fun getGUITheme(context: Context): GUITheme {


        val sharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        return try {
            val stored = sharedPreferences.getString("gui_theme", "CLASSIC") ?: "CLASSIC"
            if (GUITheme.valueOf(stored) != GUITheme.CLASSIC) {
                sharedPreferences.edit().putString("gui_theme", "CLASSIC").apply()
                GUITheme.CLASSIC
            } else {
                GUITheme.CLASSIC
            }
        } catch (e: Exception) {
            GUITheme.CLASSIC
        }
    }

    private fun initializeOverlays(context: Context) {
        val theme = getGUITheme(context)


        overlayWindows.clear()
        currentOverlayButton = null
        currentClickGUI = null
        currentClickGUIOverlay = null
        clickGUIShortcutButtons.clear()


        when (theme) {
            GUITheme.ROSE -> {

                RoseOverlayManager.initialize(context)
                currentOverlayButton = RoseOverlayButton()
            }
            GUITheme.CLICKGUI -> {
                currentOverlayButton = ClickGUIButton()
                overlayWindows.addAll(
                    ModuleManager
                        .modules
                        .filter { it.isShortcutDisplayed }
                        .map { module ->
                            val button = module.clickGUIShortcutButton
                            clickGUIShortcutButtons[module] = button
                            button
                        }
                )
            }
            GUITheme.CLASSIC -> {
                currentOverlayButton = OverlayButton()
                overlayWindows.addAll(
                    ModuleManager
                        .modules
                        .filter { it.isShortcutDisplayed }
                        .map { it.overlayShortcutButton }
                )
            }
        }


        currentOverlayButton?.let { overlayWindows.add(it) }
    }

    fun showOverlayWindow(overlayWindow: OverlayWindow) {
        overlayWindows.add(overlayWindow)

        val context = currentContext
        if (isShowing && context != null) {
            showOverlayWindow(context, overlayWindow)
        }
    }

    fun dismissOverlayWindow(overlayWindow: OverlayWindow) {
        overlayWindows.remove(overlayWindow)

        val context = currentContext
        if (isShowing && context != null) {
            dismissOverlayWindow(context, overlayWindow)
        }
    }

    fun show(context: Context) {
        currentContext = context


        initializeOverlays(context)

        val theme = getGUITheme(context)
        when (theme) {
            GUITheme.ROSE -> {
                RoseOverlayManager.showOverlayButton()
                RoseOverlayManager.updateShortcuts()
            }
            GUITheme.CLICKGUI -> {
                overlayWindows.forEach {
                    showOverlayWindow(context, it)
                }
            }
            GUITheme.CLASSIC -> {
                overlayWindows.forEach {
                    showOverlayWindow(context, it)
                }
            }
        }

        isShowing = true




        if (keyBindOverlay == null) {
            keyBindOverlay = KeyBindOverlay()
        }
        KeyBindManager.onListeningChanged = { refreshKeyBindOverlay() }
        refreshKeyBindOverlay()
    }

    fun dismiss() {
        val context = currentContext
        if (context != null) {
            keyBindOverlay?.let {
                try {
                    if (it.composeView.isAttachedToWindow) {
                        dismissOverlayWindow(context, it)
                    }
                } catch (_: Exception) {
                }
            }
            keyBindOverlay = null
            KeyBindManager.onListeningChanged = null
            runCatching { KeyBindManager.cancelListening() }
            val theme = getGUITheme(context)
            when (theme) {
                GUITheme.ROSE -> {

                    RoseOverlayManager.hideAll()
                }
                GUITheme.CLICKGUI -> {
                    overlayWindows.forEach {
                        dismissOverlayWindow(context, it)
                    }
                    currentClickGUIOverlay?.let { dismissOverlayWindow(context, it) }
                }
                GUITheme.CLASSIC -> {

                    overlayWindows.forEach {
                        dismissOverlayWindow(context, it)
                    }
                }
            }
            isShowing = false
        }
    }

    @OptIn(ExperimentalFoundationApi::class)
    private fun showOverlayWindow(context: Context, overlayWindow: OverlayWindow) {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val layoutParams = overlayWindow.layoutParams
        val composeView = overlayWindow.composeView
        composeView.setContent {
            RoseLauncherTheme {
                overlayWindow.Content()
            }
        }
        val lifecycleOwner = overlayWindow.lifecycleOwner
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        composeView.setViewTreeLifecycleOwner(lifecycleOwner)
        composeView.setViewTreeViewModelStoreOwner(object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore
                get() = overlayWindow.viewModelStore
        })
        composeView.setViewTreeSavedStateRegistryOwner(lifecycleOwner)
        composeView.compositionContext = overlayWindow.recomposer
        if (overlayWindow.firstRun) {
            overlayWindow.composeScope.launch {
                overlayWindow.recomposer.runRecomposeAndApplyChanges()
            }
            overlayWindow.firstRun = false
        }

        try {
            windowManager.addView(composeView, layoutParams)
        } catch (_: Exception) {

        }

        if (overlayWindow is KeyBindOverlay) {




            composeView.setOnKeyListener { _, keyCode, event ->
                if (event.action == android.view.KeyEvent.ACTION_DOWN) {
                    KeyBindManager.handleKeyDown(keyCode, event.repeatCount)
                } else {
                    false
                }
            }
            composeView.isFocusable = true
            composeView.isFocusableInTouchMode = true
            composeView.post { runCatching { composeView.requestFocus() } }
        }
    }

    private fun dismissOverlayWindow(context: Context, overlayWindow: OverlayWindow) {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val composeView = overlayWindow.composeView

        try {
            windowManager.removeView(composeView)
        } catch (_: Exception) {

        }
    }

    fun updateOverlayOpacity(opacity: Float) {
        overlayWindows.find { it is OverlayButton || it is ClickGUIButton }?.let { button ->
            button.layoutParams.alpha = opacity
            currentContext?.let { context ->
                (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager)
                    .updateViewLayout(button.composeView, button.layoutParams)
            }
        }
    }

    fun updateShortcutOpacity(opacity: Float) {
        overlayWindows.filter { it is OverlayShortcutButton || it is ClickGUIShortcutButton }.forEach { button ->
            button.layoutParams.alpha = opacity
            currentContext?.let { context ->
                (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager)
                    .updateViewLayout(button.composeView, button.layoutParams)
            }
        }
    }

    fun updateOverlayIcon() {
        overlayWindows.find { it is OverlayButton }?.let { button ->
            currentContext?.let { context ->
                (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager)
                    .updateViewLayout(button.composeView, button.layoutParams)
            }
        }
    }

    fun updateOverlayBorder() {
        overlayWindows.find { it is OverlayButton }?.let { button ->
            currentContext?.let { context ->
                try {
                    val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

                    if (button.composeView.isAttachedToWindow) {
                        windowManager.updateViewLayout(button.composeView, button.layoutParams)
                    }
                } catch (e: Exception) {

                }
            }
        }
    }

    fun refreshTheme() {
        val context = currentContext
        if (context != null && isShowing) {

            dismissAllOverlays()

            show(context)
        }
    }

    private fun dismissAllOverlays() {
        val context = currentContext ?: return

        keyBindOverlay?.let {
            try {
                dismissOverlayWindow(context, it)
            } catch (_: Exception) {
            }
        }
        keyBindOverlay = null


        overlayWindows.forEach {
            try {
                dismissOverlayWindow(context, it)
            } catch (_: Exception) {

            }
        }


        try {
            RoseOverlayManager.hideAll()
        } catch (_: Exception) {

        }


        overlayWindows.clear()
        currentOverlayButton = null
        currentClickGUI = null
        currentClickGUIOverlay = null
        clickGUIShortcutButtons.clear()
    }

    fun showClickGUI() {
        val context = currentContext ?: return
        if (currentClickGUIOverlay == null) {
            currentClickGUIOverlay = ClickGUIOverlay()
        }
        currentClickGUIOverlay?.let { showOverlayWindow(context, it) }
    }

    fun dismissClickGUI() {
        val context = currentContext ?: return
        currentClickGUIOverlay?.let {
            dismissOverlayWindow(context, it)
            currentClickGUIOverlay = null
        }
    }

    fun updateClickGUIShortcuts() {
        val context = currentContext ?: return
        if (!isShowing) return

        val theme = getGUITheme(context)
        if (theme != GUITheme.CLICKGUI) return

        ModuleManager.modules.forEach { module ->
            if (module.isShortcutDisplayed) {
                if (!clickGUIShortcutButtons.containsKey(module)) {
                    val button = module.clickGUIShortcutButton
                    clickGUIShortcutButtons[module] = button
                    overlayWindows.add(button)
                    showOverlayWindow(context, button)
                }
            } else {
                clickGUIShortcutButtons.remove(module)?.let { button ->
                    overlayWindows.remove(button)
                    dismissOverlayWindow(context, button)
                }
            }
        }
    }








    fun syncShortcutOverlays() {
        val context = currentContext ?: return
        if (!isShowing) return

        ModuleManager.modules.forEach { module ->
            val shown = overlayWindows
                .filterIsInstance<OverlayShortcutButton>()
                .firstOrNull { it.module === module }
            if (module.isShortcutDisplayed) {
                if (shown == null) {
                    showOverlayWindow(module.overlayShortcutButton)
                } else {
                    shown.layoutParams.x = module.shortcutX
                    shown.layoutParams.y = module.shortcutY
                    runCatching {
                        if (shown.composeView.isAttachedToWindow) {
                            (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager)
                                .updateViewLayout(shown.composeView, shown.layoutParams)
                        }
                    }
                }
            } else if (shown != null) {
                dismissOverlayWindow(shown)
            }
        }

        updateClickGUIShortcuts()
        runCatching { RoseOverlayManager.updateShortcuts() }
    }

}