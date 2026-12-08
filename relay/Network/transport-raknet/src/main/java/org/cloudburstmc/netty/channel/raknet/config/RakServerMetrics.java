















package org.cloudburstmc.netty.channel.raknet.config;

import org.cloudburstmc.netty.channel.raknet.RakChildChannel;
import org.cloudburstmc.netty.channel.raknet.RakState;

import java.net.InetAddress;
import java.net.InetSocketAddress;

public interface RakServerMetrics {

    default void channelOpen(InetSocketAddress address) {
    }

    default void channelClose(InetSocketAddress address) {
    }

    default void unconnectedPing(InetSocketAddress address) {
    }

    default void connectionInitPacket(InetSocketAddress address, int packetId) {
    }

    default void addressBlocked(InetAddress address) {
    }

    default void addressUnblocked(InetAddress address) {
    }

    default void invalidCookie(InetSocketAddress address) {
    }

    default void bytesIn(RakChildChannel channel, int count) {
    }

    default void bytesOut(RakChildChannel channel, int count) {
    }

    default void rakDatagramsIn(RakChildChannel channel, int count) {
    }

    default void rakDatagramsOut(RakChildChannel channel, int count) {
    }

    default void encapsulatedIn(RakChildChannel channel, int count) {
    }

    default void encapsulatedOut(RakChildChannel channel, int count) {
    }

    default void rakStaleDatagrams(RakChildChannel channel, int count) {
    }

    default void ackIn(RakChildChannel channel, int count) {
    }

    default void ackOut(RakChildChannel channel, int count) {
    }

    default void nackOut(RakChildChannel channel, int count) {
    }

    default void nackIn(RakChildChannel channel, int count) {
    }

    default void stateChange(RakChildChannel channel, RakState state) {
    }

    default void queuedPacketBytes(RakChildChannel channel, int count) {
    }
}
