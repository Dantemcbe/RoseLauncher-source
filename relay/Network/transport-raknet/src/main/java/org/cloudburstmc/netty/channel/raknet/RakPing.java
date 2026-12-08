















package org.cloudburstmc.netty.channel.raknet;

import java.net.InetSocketAddress;

import io.netty.buffer.ByteBuf;

public class RakPing {

    private final long pingTime;
    private final InetSocketAddress sender;

    public RakPing(long pingTime, InetSocketAddress sender) {
        this.pingTime = pingTime;
        this.sender = sender;
    }

    public long getPingTime() {
        return this.pingTime;
    }


    public InetSocketAddress getSender() {
        return this.sender;
    }

    public RakPong reply(long guid, ByteBuf pongData) {
        return new RakPong(this.pingTime, guid, pongData, this.sender);
    }
}
