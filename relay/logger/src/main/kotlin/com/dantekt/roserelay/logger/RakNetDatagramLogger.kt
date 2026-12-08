package com.dantekt.roserelay.logger

import io.netty.buffer.ByteBuf
import io.netty.channel.ChannelDuplexHandler
import io.netty.channel.ChannelHandlerContext
import io.netty.channel.ChannelPromise
import io.netty.channel.socket.DatagramPacket






class RakNetDatagramLogger(
    private val inboundLabel: String,
    private val outboundLabel: String
) : ChannelDuplexHandler() {

    override fun channelRead(ctx: ChannelHandlerContext, msg: Any) {
        log(inboundLabel, msg)
        super.channelRead(ctx, msg)
    }

    override fun write(ctx: ChannelHandlerContext, msg: Any, promise: ChannelPromise) {
        log(outboundLabel, msg)
        super.write(ctx, msg, promise)
    }

    private fun log(direction: String, msg: Any) {
        if (!PacketLogger.enabled) return
        val buffer = when (msg) {
            is DatagramPacket -> msg.content()
            is ByteBuf -> msg
            else -> return
        }
        try {
            PacketLogger.datagram(direction, buffer)
        } catch (_: Exception) {
        }
    }
}
