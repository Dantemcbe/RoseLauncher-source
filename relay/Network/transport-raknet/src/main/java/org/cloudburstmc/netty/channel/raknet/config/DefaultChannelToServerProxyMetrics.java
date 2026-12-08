















package org.cloudburstmc.netty.channel.raknet.config;

import org.cloudburstmc.netty.channel.raknet.RakChildChannel;
import org.cloudburstmc.netty.channel.raknet.RakServerChannel;
import org.cloudburstmc.netty.channel.raknet.RakState;

public class DefaultChannelToServerProxyMetrics implements RakChannelMetrics {

    public RakServerChannel parent;
    public RakChildChannel channel;

    public DefaultChannelToServerProxyMetrics(RakServerChannel parent, RakChildChannel channel) {
        this.parent = parent;
        this.channel = channel;
    }

    public void bytesIn(int count) {
        RakServerMetrics metrics = this.parent.config().getMetrics();
        if (metrics != null) {
            metrics.bytesIn(channel, count);
        }
    }

    public void bytesOut(int count) {
        RakServerMetrics metrics = this.parent.config().getMetrics();
        if (metrics != null) {
            metrics.bytesOut(channel, count);
        }
    }

    public void rakDatagramsIn(int count) {
        RakServerMetrics metrics = this.parent.config().getMetrics();
        if (metrics != null) {
            metrics.rakDatagramsIn(channel, count);
        }
    }

    public void rakDatagramsOut(int count) {
        RakServerMetrics metrics = this.parent.config().getMetrics();
        if (metrics != null) {
            metrics.rakDatagramsOut(channel, count);
        }
    }

    public void encapsulatedIn(int count) {
        RakServerMetrics metrics = this.parent.config().getMetrics();
        if (metrics != null) {
            metrics.encapsulatedIn(channel, count);
        }
    }

    public void encapsulatedOut(int count) {
        RakServerMetrics metrics = this.parent.config().getMetrics();
        if (metrics != null) {
            metrics.encapsulatedOut(channel, count);
        }
    }

    public void rakStaleDatagrams(int count) {
        RakServerMetrics metrics = this.parent.config().getMetrics();
        if (metrics != null) {
            metrics.rakStaleDatagrams(channel, count);
        }
    }

    public void ackIn(int count) {
        RakServerMetrics metrics = this.parent.config().getMetrics();
        if (metrics != null) {
            metrics.ackIn(channel, count);
        }
    }

    public void ackOut(int count) {
        RakServerMetrics metrics = this.parent.config().getMetrics();
        if (metrics != null) {
            metrics.ackOut(channel, count);
        }
    }

    public void nackOut(int count) {
        RakServerMetrics metrics = this.parent.config().getMetrics();
        if (metrics != null) {
            metrics.nackOut(channel, count);
        }
    }

    public void nackIn(int count) {
        RakServerMetrics metrics = this.parent.config().getMetrics();
        if (metrics != null) {
            metrics.nackIn(channel, count);
        }
    }

    public void stateChange(RakState state) {
        RakServerMetrics metrics = this.parent.config().getMetrics();
        if (metrics != null) {
            metrics.stateChange(channel, state);
        }
    }

    public void queuedPacketBytes(int count) {
        RakServerMetrics metrics = this.parent.config().getMetrics();
        if (metrics != null) {
            metrics.queuedPacketBytes(channel, count);
        }
    }
}
