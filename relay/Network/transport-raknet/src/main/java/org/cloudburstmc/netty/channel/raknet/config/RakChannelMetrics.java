















package org.cloudburstmc.netty.channel.raknet.config;

import org.cloudburstmc.netty.channel.raknet.RakState;

public interface RakChannelMetrics {

    default void bytesIn(int count) {
    }

    default void bytesOut(int count) {
    }

    default void rakDatagramsIn(int count) {
    }

    default void rakDatagramsOut(int count) {
    }

    default void encapsulatedIn(int count) {
    }

    default void encapsulatedOut(int count) {
    }

    default void rakStaleDatagrams(int count) {
    }

    default void ackIn(int count) {
    }

    default void ackOut(int count) {
    }

    default void nackOut(int count) {
    }

    default void nackIn(int count) {
    }

    default void stateChange(RakState state) {
    }

    default void queuedPacketBytes(int count) {
    }
}
