















package org.cloudburstmc.netty.channel.raknet;

import org.cloudburstmc.netty.channel.raknet.config.RakChannelConfig;

import io.netty.channel.Channel;
import io.netty.channel.ChannelPipeline;

public interface RakChannel extends Channel {

    ChannelPipeline rakPipeline();

    @Override
    RakChannelConfig config();
}
