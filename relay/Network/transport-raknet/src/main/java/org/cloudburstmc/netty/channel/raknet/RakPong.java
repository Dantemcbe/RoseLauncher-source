















package org.cloudburstmc.netty.channel.raknet;

import java.net.InetSocketAddress;

import io.netty.buffer.ByteBuf;
import io.netty.util.AbstractReferenceCounted;
import io.netty.util.ReferenceCountUtil;

public class RakPong extends AbstractReferenceCounted {

    private final long pingTime;
    private final long guid;
    private final ByteBuf pongData;
    private final InetSocketAddress sender;

    public RakPong(long pingTime, long guid, ByteBuf pongData, InetSocketAddress sender) {
        this.pingTime = pingTime;
        this.guid = guid;
        this.pongData = pongData;
        this.sender = sender;
    }

    public long getPingTime() {
        return this.pingTime;
    }

    public long getGuid() {
        return this.guid;
    }

    public ByteBuf getPongData() {
        return this.pongData;
    }

    public InetSocketAddress getSender() {
        return this.sender;
    }

    @Override
    protected void deallocate() {
        ReferenceCountUtil.release(this.pongData);
    }

    @Override
    public RakPong touch(Object hint) {
        if (pongData != null) {
            pongData.touch(hint);
        }
        return this;
    }
}
