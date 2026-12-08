package com.dantekt.roselauncher.service

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.WindowManager
import android.graphics.PixelFormat
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.dantekt.roselauncher.game.AccountManager
import com.dantekt.roselauncher.game.GameSession
import com.dantekt.roselauncher.game.ModuleManager
import com.dantekt.roselauncher.game.module.misc.PacketLoggerModule
import com.dantekt.roselauncher.game.module.visual.BlockESPModule
import com.dantekt.roselauncher.game.module.visual.ESPModule
import com.dantekt.roselauncher.model.CaptureModeModel
import com.dantekt.roselauncher.model.GameSettingsModel
import com.dantekt.roselauncher.overlay.OverlayManager
import com.dantekt.roselauncher.render.RenderOverlayView
import com.dantekt.roserelay.RoseRelay
import com.dantekt.roserelay.RoseRelaySession
import com.dantekt.roserelay.address.RoseAddress
import com.dantekt.roserelay.address.clearJvmDnsCache
import com.dantekt.roserelay.address.disableJvmDnsCache
import com.dantekt.roserelay.definition.Definitions
import com.dantekt.roserelay.listener.AutoCodecPacketListener
import com.dantekt.roserelay.listener.GamingPacketHandler
import com.dantekt.roserelay.listener.OnlineLoginPacketListener
import com.dantekt.roserelay.listener.TransferPacketListener
import com.dantekt.roserelay.logger.PacketLogger
import com.dantekt.roserelay.util.captureGamePacket
import kotlin.concurrent.thread

@Suppress("MemberVisibilityCanBePrivate")
object Services {

    private val handler = Handler(Looper.getMainLooper())

    private var roseRelay: RoseRelay? = null
    private var thread: Thread? = null

    private var renderView: RenderOverlayView? = null
    private var windowManager: WindowManager? = null

    var isActive by mutableStateOf(false)
    var detectedProtocolVersion by mutableStateOf<Int?>(null)
    var detectedMinecraftVersion by mutableStateOf<String?>(null)

    fun toggle(context: Context, captureModeModel: CaptureModeModel) {
        if (!isActive) {
            on(context, captureModeModel)
            return
        }

        off()
    }






    fun restart(context: Context, captureModeModel: CaptureModeModel) {
        thread(name = "RoseRelayRestart") {
            offSync()

            try {
                Thread.sleep(300)
            } catch (_: Exception) {}
            on(context, captureModeModel)
        }
    }







    private fun clearNetworkCaches() {
        disableJvmDnsCache()
        clearJvmDnsCache()
    }

    private fun on(context: Context, captureModeModel: CaptureModeModel) {
        if (thread != null) return

        roseRelay?.let { relay ->
            try {
                relay.stop()
            } catch (_: Exception) {}
        }
        roseRelay = null

        isActive = true
        handler.post {
            OverlayManager.show(context)
        }

        setupOverlay(context)

        thread = thread(
            name = "RoseRelayThread",
            priority = Thread.MAX_PRIORITY
        ) {
            runCatching {
                ModuleManager.loadConfig()
            }.exceptionOrNull()?.let {
                it.printStackTrace()
                context.toast("Load configuration error: ${it.message}")
            }

            runCatching {
                Definitions.loadBlockPalette()
            }.exceptionOrNull()?.let {
                it.printStackTrace()
                context.toast("Load block palette error: ${it.message}")
            }

            runCatching {
                ModuleManager.modules.filterIsInstance<PacketLoggerModule>()
                    .forEach { it.ensureRunning() }
                PacketLogger.event("relay starting")
            }.exceptionOrNull()?.let {
                it.printStackTrace()
            }

            val selectedAccount = AccountManager.selectedAccount



            runCatching { AccountManager.warmupSelectedAccount() }

            runCatching {
                clearNetworkCaches()

                val remoteAddress = RoseAddress(
                    captureModeModel.serverHostName,
                    captureModeModel.serverPort
                )

                roseRelay = captureGamePacket(
                    localAddress = RoseAddress("0.0.0.0", 19132),
                    remoteAddress = remoteAddress
                ) {
                    initModules(this)
                    listeners.add(AutoCodecPacketListener(this))
                    selectedAccount?.let { OnlineLoginPacketListener(this, it) }
                        ?.let { listeners.add(it) }
                    listeners.add(TransferPacketListener(this))
                    listeners.add(GamingPacketHandler(this))
                }


                roseRelay?.onSessionDisconnected = null
            }.exceptionOrNull()?.let {
                it.printStackTrace()
                context.toast("Start RoseRelay error: ${it.message}")
            }
        }
    }

    private fun off() {
        thread(name = "RoseRelayStop") {
            offSync()
        }
    }


    private fun offSync() {
        ModuleManager.saveConfig()

        runCatching { PacketLogger.event("relay stopping") }
        runCatching { PacketLogger.disable() }

        roseRelay?.let { relay ->
            try {
                relay.stop()
            } catch (_: Exception) {}
        }
        roseRelay = null

        clearNetworkCaches()

        handler.post {
            OverlayManager.dismiss()
        }
        removeOverlay()
        isActive = false
        if (Thread.currentThread().name != "RoseRelayThread") {

            try {
                thread?.interrupt()
            } catch (_: Exception) {}
        }
        thread = null
    }

    private fun Context.toast(message: String) {
        handler.post {
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        }
    }

    private fun initModules(roseRelaySession: RoseRelaySession) {
        val session = GameSession(roseRelaySession)
        roseRelaySession.listeners.add(session)

        roseRelaySession.listeners.add(com.dantekt.roserelay.listener.VersionTrackingListener() { protocol, version ->
            detectedProtocolVersion = protocol
            detectedMinecraftVersion = version
        })

        for (module in ModuleManager.modules) {
            module.session = session
        }
    }

    private fun setupOverlay(context: Context) {
        windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val params = WindowManager.LayoutParams().apply {
            width = WindowManager.LayoutParams.MATCH_PARENT
            height = WindowManager.LayoutParams.MATCH_PARENT
            type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
            }
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            format = PixelFormat.TRANSLUCENT

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alpha = 0.8f
                flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                setFitInsetsTypes(0)
                setFitInsetsSides(0)
            }
        }

        renderView = RenderOverlayView(context)
        renderView?.attach(windowManager, params)
        ESPModule.setRenderView(renderView!!)
        BlockESPModule.setRenderView(renderView!!)

        handler.post {
            try {
                windowManager?.addView(renderView, params)
            } catch (e: Exception) {
                e.printStackTrace()
                context.toast("Failed to add overlay view: ${e.message}")
            }
        }
    }

    private fun removeOverlay() {
        renderView?.let { view ->
            try {
                view.destroy()
            } catch (_: Exception) {
                try {
                    windowManager?.removeView(view)
                } catch (_: Exception) {
                }
            }
            renderView = null
        }
    }
}
