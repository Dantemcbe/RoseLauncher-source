package com.dantekt.roselauncher.overlay.gui.rose

import android.annotation.SuppressLint
import com.dantekt.roselauncher.overlay.OverlayWindow
import com.dantekt.roselauncher.overlay.OverlayLifecycleOwner
import android.content.Context
import android.view.WindowManager
import androidx.compose.ui.platform.compositionContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.dantekt.roselauncher.game.Module
import com.dantekt.roselauncher.ui.theme.RoseLauncherTheme
import kotlinx.coroutines.launch

@SuppressLint("StaticFieldLeak")
object RoseOverlayManager {
    var context: Context? = null
        private set
    private var overlayButton: RoseOverlayButton? = null
    private var clickGUI: RoseClickGUI? = null
    private var moduleSettingsOverlay: RoseModuleSettingsOverlay? = null
    private val shortcutButtons = mutableMapOf<Module, RoseShortcutButton>()
    private var isInitialized = false

    fun initialize(context: Context) {
        this.context = context
        isInitialized = true
    }

    fun showOverlayButton() {
        if (!isInitialized) return

        hideOverlayButton()
        overlayButton = RoseOverlayButton().apply {
            show(context!!)
        }
    }

    fun hideOverlayButton() {
        overlayButton?.hide()
        overlayButton = null
    }

    fun showClickGUI() {
        if (!isInitialized) return

        hideClickGUI()
        clickGUI = RoseClickGUI().apply {
            show(context!!)
        }
    }

    fun hideClickGUI() {
        clickGUI?.hide()
        clickGUI = null
    }

    fun showModuleSettings(module: Module) {
        if (!isInitialized) return

        hideModuleSettings()
        moduleSettingsOverlay = RoseModuleSettingsOverlay(module).apply {
            show(context!!)
        }
    }

    fun hideModuleSettings() {
        moduleSettingsOverlay?.hide()
        moduleSettingsOverlay = null
    }

    fun hide() {
        hideClickGUI()
        hideModuleSettings()
    }

    fun showShortcut(module: Module) {
        if (!isInitialized) return

        hideShortcut(module)
        val shortcutButton = module.roseShortcutButton
        shortcutButtons[module] = shortcutButton
        shortcutButton.show(context!!)
    }

    fun hideShortcut(module: Module) {
        shortcutButtons.remove(module)?.hide()
    }

    fun updateShortcuts() {
        if (!isInitialized) return

        com.dantekt.roselauncher.game.ModuleManager.modules.forEach { module ->
            if (module.isShortcutDisplayed) {
                if (!shortcutButtons.containsKey(module)) {
                    showShortcut(module)
                }
            } else {
                hideShortcut(module)
            }
        }
    }

    fun hideAllShortcuts() {
        shortcutButtons.keys.toList().forEach { module ->
            hideShortcut(module)
        }
    }

    fun hideAll() {
        hideOverlayButton()
        hideClickGUI()
        hideModuleSettings()
        hideAllShortcuts()
    }

    fun dismissOverlayWindow(window: OverlayWindow) {
        when (window) {
            is RoseClickGUI -> hideClickGUI()
            is RoseModuleSettingsOverlay -> hideModuleSettings()
            is RoseOverlayButton -> hideOverlayButton()
            is RoseShortcutButton -> {
                shortcutButtons.entries.find { it.value == window }?.let { entry ->
                    hideShortcut(entry.key)
                }
            }
        }
    }

    fun updateOverlayIcon() {
        overlayButton?.let { button ->
            context?.let { ctx ->
                try {
                    val windowManager = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                    windowManager.updateViewLayout(button.composeView, button.layoutParams)
                } catch (e: Exception) {

                }
            }
        }
    }

    fun updateOverlayBorder() {
        overlayButton?.let { button ->
            context?.let { ctx ->
                try {
                    val windowManager = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                    windowManager.updateViewLayout(button.composeView, button.layoutParams)
                } catch (e: Exception) {

                }
            }
        }
    }

    fun updateOverlayOpacity(opacity: Float) {
        overlayButton?.let { button ->
            context?.let { ctx ->
                try {
                    button.layoutParams.alpha = opacity
                    val windowManager = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                    windowManager.updateViewLayout(button.composeView, button.layoutParams)
                } catch (e: Exception) {
                }
            }
        }
    }

    fun updateShortcutOpacity(opacity: Float) {
        shortcutButtons.values.forEach { button ->
            context?.let { ctx ->
                try {
                    button.layoutParams.alpha = opacity
                    val windowManager = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                    windowManager.updateViewLayout(button.composeView, button.layoutParams)
                } catch (e: Exception) {
                }
            }
        }
    }

}


fun OverlayWindow.show(context: Context) {
    val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    val layoutParams = this.layoutParams
    val composeView = this.composeView

    composeView.setContent {
        RoseLauncherTheme {
            this@show.Content()
        }
    }

    val lifecycleOwner = this.lifecycleOwner
    lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    composeView.setViewTreeLifecycleOwner(lifecycleOwner)
    composeView.setViewTreeViewModelStoreOwner(object : ViewModelStoreOwner {
        override val viewModelStore: ViewModelStore
            get() = this@show.viewModelStore
    })
    composeView.setViewTreeSavedStateRegistryOwner(lifecycleOwner)
    composeView.compositionContext = this.recomposer

    if (this.firstRun) {
        this.composeScope.launch {
            this@show.recomposer.runRecomposeAndApplyChanges()
        }
        this.firstRun = false
    }

    try {
        windowManager.addView(composeView, layoutParams)
    } catch (_: Exception) {
    }
}

fun OverlayWindow.hide() {
    val context = RoseOverlayManager.context ?: return
    val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    val composeView = this.composeView

    try {
        windowManager.removeView(composeView)
    } catch (_: Exception) {
    }
}
