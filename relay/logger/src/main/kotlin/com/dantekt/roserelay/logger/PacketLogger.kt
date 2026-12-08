package com.dantekt.roserelay.logger

import io.netty.buffer.ByteBuf
import org.cloudburstmc.protocol.bedrock.netty.BedrockPacketWrapper
import org.cloudburstmc.protocol.bedrock.packet.BedrockPacket
import org.cloudburstmc.protocol.bedrock.packet.UnknownPacket
import java.io.BufferedWriter
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

object PacketLogger {

    @Volatile var enabled = false
        private set

    @Volatile var logDir: File? = null

    @Volatile var hexDump = true

    @Volatile var maxHexBytes = 48






    @Volatile var dumpAllPackets = true


    @Volatile var skipDumpPackets: Set<String> = emptySet()


    @Volatile var maxDumpChars = 4000


    @Volatile var logEgress = true



    @Volatile var datagramLogLimit = 600


    @Volatile var maxKeptSessions = 10


    @Volatile var detailedPackets: Set<String> = setOf("PlayerAuthInputPacket", "NetworkSettingsPacket", "CameraPresetsPacket", "MovePlayerPacket")

    var currentFile: File? = null
        private set

    private val datagramCount = AtomicLong()
    private var writer: BufferedWriter? = null
    private var executor: ExecutorService? = null

    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS")
    private val fileNameFormat = SimpleDateFormat("yyyyMMdd_HHmmss")

    private val rakNetNames = mapOf(
        0x00 to "CONNECTED_PING",
        0x01 to "UNCONNECTED_PING",
        0x02 to "UNCONNECTED_PING_OPEN_CONNECTIONS",
        0x03 to "CONNECTED_PONG",
        0x04 to "DETECT_LOST_CONNECTION",
        0x05 to "OPEN_CONNECTION_REQUEST_1",
        0x06 to "OPEN_CONNECTION_REPLY_1",
        0x07 to "OPEN_CONNECTION_REQUEST_2",
        0x08 to "OPEN_CONNECTION_REPLY_2",
        0x09 to "CONNECTION_REQUEST",
        0x10 to "CONNECTION_REQUEST_ACCEPTED",
        0x11 to "CONNECTION_REQUEST_FAILED",
        0x12 to "ALREADY_CONNECTED",
        0x13 to "NEW_INCOMING_CONNECTION",
        0x14 to "NO_FREE_INCOMING_CONNECTIONS",
        0x15 to "DISCONNECTION_NOTIFICATION",
        0x16 to "CONNECTION_LOST",
        0x17 to "CONNECTION_BANNED",
        0x19 to "INCOMPATIBLE_PROTOCOL_VERSION",
        0x1a to "IP_RECENTLY_CONNECTED",
        0x1b to "TIMESTAMP",
        0x1c to "UNCONNECTED_PONG",
        0x1d to "ADVERTISE_SYSTEM"
    )





    fun enableDefault(): File {
        val dir = File(System.getProperty("user.dir"), "logs")
        enable(dir)
        return dir
    }

    fun enable(dir: File) {        synchronized(this) {
            closeLocked()
            logDir = dir
            dir.mkdirs()
            pruneOldSessions(dir)
            val file = File(dir, "session_${fileNameFormat.format(Date())}.log")
            writer = BufferedWriter(FileWriter(file, true))
            executor = Executors.newSingleThreadExecutor { r ->
                Thread(r, "RosePacketLogger").apply { isDaemon = true }
            }
            currentFile = file
            datagramCount.set(0)
            enabled = true
            writeLocked("EVENT logging started")
        }
    }

    fun disable() {
        synchronized(this) {
            if (!enabled) return
            writeLocked("EVENT logging stopped")
            closeLocked()
            enabled = false
        }
    }

    fun event(message: String) {
        if (!enabled) return
        write("EVENT $message")
    }






    fun datagram(direction: String, buffer: ByteBuf) {
        if (!enabled) return
        if (datagramCount.incrementAndGet() > datagramLogLimit) return
        try {
            val slice = buffer.slice()
            val length = slice.readableBytes()
            if (length == 0) return
            val firstByte = slice.getByte(0).toInt() and 0xFF
            val name = rakNetName(firstByte)
            val hex = if (hexDump && maxHexBytes > 0) hexOf(slice, maxHexBytes) else ""
            write("RAK  $direction len=$length $name $hex")
        } catch (_: Exception) {
        }
    }





    fun bedrock(direction: String, wrapper: BedrockPacketWrapper) {
        if (!enabled) return
        try {
            val packet = wrapper.packet
            val name = packet?.javaClass?.simpleName ?: "UnknownPacket"
            val buffer = wrapper.packetBuffer
            val payloadLength: Int
            val hex: String
            if (buffer != null) {
                payloadLength = buffer.readableBytes() - wrapper.headerLength
                hex = if (hexDump && maxHexBytes > 0 && payloadLength > 0) {
                    hexOf(buffer.slice(wrapper.headerLength, payloadLength), maxHexBytes)
                } else ""
            } else {
                payloadLength = -1
                hex = ""
            }
            write("PKT  $direction id=0x${"%02x".format(wrapper.packetId)} $name len=$payloadLength $hex")
            if (packet != null && shouldDump(name)) {
                write("DUMP $direction ${truncate(packet.toString())}")
            }
        } catch (_: Exception) {
        }
    }

    private fun shouldDump(name: String): Boolean {
        if (name in skipDumpPackets) return false
        return dumpAllPackets || name in detailedPackets
    }

    private fun truncate(text: String): String {
        return if (text.length > maxDumpChars) {
            text.take(maxDumpChars) + " <...${text.length - maxDumpChars} chars>"
        } else {
            text
        }
    }







    fun egress(direction: String, packet: BedrockPacket) {
        if (!enabled || !logEgress) return
        try {
            val line = if (packet is UnknownPacket) {
                val buf = packet.payload
                val len = buf?.readableBytes() ?: -1
                val hex = if (buf != null && hexDump && maxHexBytes > 0 && len > 0) hexOf(buf.slice(), maxHexBytes) else ""
                "OUT  $direction id=0x${"%02x".format(packet.packetId)} len=$len $hex"
            } else {
                val text = runCatching { truncate(packet.toString()) }.getOrDefault("?")
                "OUT  $direction ${packet.javaClass.simpleName} (generated) $text"
            }
            write(line)
        } catch (_: Exception) {
        }
    }

    private fun rakNetName(firstByte: Int): String {
        if (firstByte < 0x80) {
            return rakNetNames[firstByte] ?: "UNKNOWN_RAK(0x%02x)".format(firstByte)
        }
        return when (firstByte and 0xC0) {
            0xC0 -> "ACK"
            0xA0 -> "NACK"
            else -> "DATAGRAM(seq=${firstByte and 0x3F})"
        }
    }

    private fun hexOf(buffer: ByteBuf, maxBytes: Int): String {
        val length = minOf(buffer.readableBytes(), maxBytes)
        val sb = StringBuilder(length * 3 + 6)
        sb.append("hex=")
        for (i in 0 until length) {
            if (i > 0) sb.append(' ')
            sb.append("%02x".format(buffer.getByte(i).toInt() and 0xFF))
        }
        if (buffer.readableBytes() > maxBytes) sb.append(" (+${buffer.readableBytes() - maxBytes})")
        return sb.toString()
    }

    private fun write(line: String) {
        synchronized(this) {
            val exec = executor ?: return
            val w = writer ?: return
            if (exec.isShutdown) return
            exec.execute {
                try {
                    w.write("[${timeFormat.format(Date())}] $line")
                    w.newLine()
                    w.flush()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun writeLocked(line: String) {
        try {
            writer?.let {
                it.write("[${timeFormat.format(Date())}] $line")
                it.newLine()
                it.flush()
            }
        } catch (_: Exception) {
        }
    }

    private fun pruneOldSessions(dir: File) {
        try {
            val sessions = dir.listFiles { f -> f.isFile && f.name.startsWith("session_") && f.name.endsWith(".log") }
                ?.sortedBy { it.lastModified() } ?: return
            val excess = sessions.size - (maxKeptSessions - 1)
            for (i in 0 until excess) {
                runCatching { sessions[i].delete() }
            }
        } catch (_: Exception) {
        }
    }

    private fun closeLocked() {        val exec = executor
        executor = null
        writer?.let { w ->
            try {
                if (exec != null && !exec.isShutdown) {
                    exec.shutdown()
                    exec.awaitTermination(2, TimeUnit.SECONDS)
                }
                w.flush()
                w.close()
            } catch (_: Exception) {
            }
        }
        writer = null
        currentFile = null
    }
}
