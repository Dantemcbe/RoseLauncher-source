















package org.cloudburstmc.netty.channel.raknet.config;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelOption;

public class RakChannelOption<T> extends ChannelOption<T> {




    public static final ChannelOption<Integer> RAK_MAX_CHANNELS =
            valueOf(RakChannelOption.class, "RAK_MAX_CHANNELS");




    public static final ChannelOption<Integer> RAK_ORDERING_CHANNELS =
            valueOf(RakChannelOption.class, "RAK_ORDERING_CHANNELS");




    public static final ChannelOption<Integer> RAK_MTU =
            valueOf(RakChannelOption.class, "RAK_MTU");




    public static final ChannelOption<Integer> RAK_MAX_MTU =
            valueOf(RakChannelOption.class, "RAK_MAX_MTU");




    public static final ChannelOption<Integer> RAK_MIN_MTU =
            valueOf(RakChannelOption.class, "RAK_MIN_MTU");




    public static final ChannelOption<Long> RAK_GUID =
            valueOf(RakChannelOption.class, "RAK_GUID");




    public static final ChannelOption<Long> RAK_REMOTE_GUID =
            valueOf(RakChannelOption.class, "RAK_REMOTE_GUID");




    public static final ChannelOption<Integer> RAK_MAX_CONNECTIONS =
            valueOf(RakChannelOption.class, "RAK_MAX_CONNECTIONS");




    public static final ChannelOption<Integer> RAK_PROTOCOL_VERSION =
            valueOf(RakChannelOption.class, "RAK_PROTOCOL_VERSION");






    public static final ChannelOption<int[]> RAK_SUPPORTED_PROTOCOLS =
            valueOf(RakChannelOption.class, "RAK_SUPPORTED_PROTOCOLS");




    public static final ChannelOption<ByteBuf> RAK_UNCONNECTED_MAGIC =
            valueOf(RakChannelOption.class, "RAK_UNCONNECTED_MAGIC");




    public static final ChannelOption<Long> RAK_CONNECT_TIMEOUT =
            valueOf(RakChannelOption.class, "RAK_CONNECT_TIMEOUT");




    public static final ChannelOption<RakChannelMetrics> RAK_METRICS =
            valueOf(RakChannelOption.class, "RAK_METRICS");




    public static final ChannelOption<RakServerMetrics> RAK_SERVER_METRICS =
            valueOf(RakChannelOption.class, "RAK_SERVER_METRICS");




    public static final ChannelOption<ByteBuf> RAK_ADVERTISEMENT =
            valueOf(RakChannelOption.class, "RAK_ADVERTISEMENT");




    public static final ChannelOption<Boolean> RAK_HANDLE_PING =
            valueOf(RakChannelOption.class, "RAK_HANDLE_PING");




    public static final ChannelOption<Long> RAK_SESSION_TIMEOUT =
            valueOf(RakChannelOption.class, "RAK_SESSION_TIMEOUT");




    public static final ChannelOption<Boolean> RAK_AUTO_FLUSH =
            valueOf(RakChannelOption.class, "RAK_AUTO_FLUSH");





    public static final ChannelOption<Integer> RAK_FLUSH_INTERVAL =
            valueOf(RakChannelOption.class, "RAK_FLUSH_INTERVAL");





    public static final ChannelOption<Integer> RAK_PACKET_LIMIT =
            valueOf(RakChannelOption.class, "RAK_PACKET_LIMIT");





    public static final ChannelOption<Integer> RAK_GLOBAL_PACKET_LIMIT =
            valueOf(RakChannelOption.class, "RAK_GLOBAL_PACKET_LIMIT");




    public static final ChannelOption<Boolean> RAK_COMPATIBILITY_MODE =
            valueOf(RakChannelOption.class, "RAK_COMPATIBILITY_MODE");




    public static final ChannelOption<Integer[]> RAK_MTU_SIZES =
            valueOf(RakChannelOption.class, "RAK_MTU_SIZES");




    public static final ChannelOption<Boolean> RAK_IP_DONT_FRAGMENT =
            valueOf(RakChannelOption.class, "RAK_IP_DONT_FRAGMENT");




    public static final ChannelOption<Integer> RAK_CLIENT_INTERNAL_ADDRESSES =
            valueOf(RakChannelOption.class, "RAK_CLIENT_INTERNAL_ADDRESSES");





    public static final ChannelOption<Integer> RAK_TIME_BETWEEN_SEND_CONNECTION_ATTEMPTS_MS =
            valueOf(RakChannelOption.class, "RAK_TIME_BETWEEN_SEND_CONNECTION_ATTEMPTS_MS");




    public static final ChannelOption<Integer> RAK_MAX_QUEUED_BYTES =
            valueOf(RakChannelOption.class, "RAK_MAX_QUEUED_BYTES");




    public static final ChannelOption<RakServerCookieMode> RAK_SERVER_COOKIE_MODE =
            valueOf(RakChannelOption.class, "RAK_SERVER_COOKIE_MODE");




    public static final ChannelOption<byte[]> RAK_SERVER_COOKIE_SECRET =
            valueOf(RakChannelOption.class, "RAK_SERVER_COOKIE_SECRET");

    @SuppressWarnings("deprecation")
    protected RakChannelOption() {
        super(null);
    }
}
