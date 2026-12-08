















package org.cloudburstmc.netty.channel.raknet.config;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelConfig;
import org.cloudburstmc.netty.util.SipHash;

public interface RakServerChannelConfig extends ChannelConfig {

    int getMaxChannels();

    RakServerChannelConfig setMaxChannels(int maxChannels);

    long getGuid();

    RakServerChannelConfig setGuid(long guid);

    int[] getSupportedProtocols();

    RakServerChannelConfig setSupportedProtocols(int[] supportedProtocols);

    int getMaxConnections();

    RakServerChannelConfig setMaxConnections(int maxConnections);

    ByteBuf getUnconnectedMagic();

    RakServerChannelConfig setUnconnectedMagic(ByteBuf unconnectedMagic);

    ByteBuf getAdvertisement();

    RakServerChannelConfig setAdvertisement(ByteBuf advertisement);

    boolean getHandlePing();

    RakServerChannelConfig setHandlePing(boolean handlePing);

    int getMaxMtu();

    RakServerChannelConfig setMaxMtu(int mtu);

    int getMinMtu();

    RakServerChannelConfig setMinMtu(int mtu);

    int getPacketLimit();

    void setPacketLimit(int limit);

    int getGlobalPacketLimit();

    void setGlobalPacketLimit(int limit);

    void setMetrics(RakServerMetrics metrics);

    RakServerMetrics getMetrics();

    void setIpDontFragment(boolean ipDontFragment);

    boolean getIpDontFragment();

    RakServerCookieMode getCookieMode();
    RakServerChannelConfig setCookieMode(RakServerCookieMode mode);

    byte[] getCookieSecret();
    RakServerChannelConfig setCookieSecret(byte[] secret);

    SipHash getSipHash();
}
