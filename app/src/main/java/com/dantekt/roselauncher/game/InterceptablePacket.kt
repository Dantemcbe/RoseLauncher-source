package com.dantekt.roselauncher.game

import org.cloudburstmc.protocol.bedrock.packet.BedrockPacket

data class InterceptablePacket(val packet: BedrockPacket) {

    var isIntercepted = false
        private set

    var isModified = false
        private set

    fun intercept() {
        isIntercepted = true
    }

    fun markModified() {
        isModified = true
    }

}
