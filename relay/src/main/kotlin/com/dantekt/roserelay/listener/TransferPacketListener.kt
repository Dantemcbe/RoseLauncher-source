package com.dantekt.roserelay.listener

import com.dantekt.roserelay.RoseRelaySession
import com.dantekt.roserelay.address.RoseAddress
import com.dantekt.roserelay.logger.PacketLogger
import org.cloudburstmc.protocol.bedrock.packet.BedrockPacket
import org.cloudburstmc.protocol.bedrock.packet.TransferPacket

@Suppress("MemberVisibilityCanBePrivate")
class TransferPacketListener(
    val roseRelaySession: RoseRelaySession
) : RoseRelayPacketListener {

    override fun beforeServerBound(packet: BedrockPacket): Boolean {
        if (packet is TransferPacket) {




            val remoteAddress = RoseAddress(packet.address, packet.port)
            val localAddress = roseRelaySession.roseRelay.localAddress

            val loopbackHost = if (localAddress.hostName == "0.0.0.0") "127.0.0.1" else localAddress.hostName
            println("Transfer requested by server to ${remoteAddress.hostName}:${remoteAddress.port}, " +
                "rerouting client via $loopbackHost:${localAddress.port}")
            PacketLogger.event("transfer ${remoteAddress.hostName}:${remoteAddress.port} -> client via $loopbackHost:${localAddress.port}")
            roseRelaySession.roseRelay.remoteAddress = remoteAddress
            roseRelaySession.clientBoundImmediately(TransferPacket().apply {
                address = loopbackHost
                port = localAddress.port
            })





            roseRelaySession.suppressServerDisconnect = true
            roseRelaySession.suppressClientDisconnect = true
            runCatching { roseRelaySession.client?.disconnect() }
            roseRelaySession.roseRelay.connectionManager?.cleanup()
            roseRelaySession.roseRelay.roseRelaySession = null
            return true
        }
        return false
    }

}