package com.dantekt.roselauncher.game.module.misc

import com.dantekt.roselauncher.application.AppContext
import com.dantekt.roselauncher.game.InterceptablePacket
import com.dantekt.roselauncher.game.Module
import com.dantekt.roselauncher.game.ModuleCategory
import com.dantekt.roserelay.logger.PacketLogger
import java.io.File

class PacketLoggerModule : Module("packet_logger", ModuleCategory.Misc, defaultEnabled = true) {

    private val dumpAll by boolValue("dump_all", true)
    private val hexDump by boolValue("hex_dump", true)
    private val maxHex by intValue("max_hex", 48, 0..4096)
    private val logEgress by boolValue("log_egress", true)
    private val maxDumpChars by intValue("max_dump_chars", 4000, 256..200000)





    private val skipDump by stringValue("skip_dump", "", null)

    fun logsDir(): File =
        AppContext.instance.getExternalFilesDir("logs") ?: File(AppContext.instance.filesDir, "logs")


    fun applySettings() {
        PacketLogger.dumpAllPackets = dumpAll
        PacketLogger.hexDump = hexDump
        PacketLogger.maxHexBytes = maxHex
        PacketLogger.logEgress = logEgress
        PacketLogger.maxDumpChars = maxDumpChars
        PacketLogger.skipDumpPackets = skipDump
            .split(',', ' ', '\n')
            .map { it.trim().removeSuffix(".class") }
            .filter { it.isNotEmpty() }
            .toSet()
    }


    fun ensureRunning() {
        if (isEnabled) {
            applySettings()
            runCatching { PacketLogger.enable(logsDir()) }
            PacketLogger.event("packet logger module on, logs=${logsDir().absolutePath}")
        }
    }

    override fun beforePacketBound(interceptablePacket: InterceptablePacket) {


        if (isEnabled) {
            applySettings()
        }
    }

    override fun onEnabled() {
        super.onEnabled()
        applySettings()
        runCatching { PacketLogger.enable(logsDir()) }
    }

    override fun onDisabled() {
        super.onDisabled()
        runCatching { PacketLogger.disable() }
    }
}
