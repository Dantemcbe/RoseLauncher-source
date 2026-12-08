package com.dantekt.roselauncher.application

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Process
import com.dantekt.roselauncher.activity.CrashHandlerActivity
import com.dantekt.roselauncher.overlay.OverlayManager
import com.dantekt.roserelay.util.AuthUtils

class AppContext : Application(), Thread.UncaughtExceptionHandler {

    companion object {

        lateinit var instance: AppContext
            private set

    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        Thread.setDefaultUncaughtExceptionHandler(this)
        initStableDeviceId()
        trackLauncherForeground()
    }






    private fun trackLauncherForeground() {
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            private var resumed = 0

            override fun onActivityResumed(activity: Activity) {
                resumed++
                OverlayManager.setLauncherForeground(true)
            }

            override fun onActivityPaused(activity: Activity) {
                if (--resumed <= 0) {
                    resumed = 0
                    OverlayManager.setLauncherForeground(false)
                }
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityStarted(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }






    private fun initStableDeviceId() {
        runCatching {
            val file = filesDir.resolve("rose_device_id")
            val existing = runCatching { file.readText().trim() }.getOrNull()
            val deviceId = if (!existing.isNullOrEmpty()) {
                existing
            } else {
                AuthUtils.randomDeviceId().also { runCatching { file.writeText(it) } }
            }
            AuthUtils.deviceIdProvider = { deviceId }
        }
    }

    override fun uncaughtException(t: Thread, e: Throwable) {
        val stackTrace = e.stackTraceToString()
        val deviceInfo = buildString {
            val declaredFields = Build::class.java.declaredFields
            for (field in declaredFields) {
                field.isAccessible = true
                try {
                    val name = field.name
                    var value = field.get(null)

                    if (value == null) {
                        value = "null"
                    } else if (value.javaClass.isArray) {
                        value = (value as Array<out Any?>).contentDeepToString()
                    }

                    append(name)
                    append(": ")
                    appendLine(value)
                } catch (_: Throwable) {
                }
            }
        }

        val crashMessage = buildString {
            appendLine("An unexpected exception / error happened!")
            appendLine("Please tell the developer to fix it!")
            appendLine()
            appendLine(deviceInfo)
            appendLine("Thread: ${t.name}")
            appendLine("Thread Group: ${t.threadGroup?.name}")
            appendLine()
            appendLine("Stack Trace: $stackTrace")
        }

        try {
            val crashLogsDir = getExternalFilesDir("crash_logs") ?: filesDir.resolve("crash_logs")
            crashLogsDir.mkdirs()

            val timestamp = java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", java.util.Locale.getDefault())
                .format(java.util.Date())
            val crashFile = crashLogsDir.resolve("crash_$timestamp.txt")

            crashFile.writeText(crashMessage)
        } catch (_: Exception) {
        }

        startActivity(Intent(this, CrashHandlerActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra("message", crashMessage)
        })
        Process.killProcess(Process.myPid())
    }

}