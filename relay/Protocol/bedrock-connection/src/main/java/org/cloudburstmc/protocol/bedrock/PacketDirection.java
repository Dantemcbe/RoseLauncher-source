package org.cloudburstmc.protocol.bedrock;

import io.netty.util.AttributeKey;
import lombok.Getter;
import org.cloudburstmc.protocol.bedrock.data.PacketRecipient;

@Getter
public enum PacketDirection {



    CLIENT_BOUND(PacketRecipient.SERVER, PacketRecipient.CLIENT),



    SERVER_BOUND(PacketRecipient.CLIENT, PacketRecipient.SERVER);

    public static final AttributeKey<PacketDirection> ATTRIBUTE = AttributeKey.valueOf("packet_direction");

    private final PacketRecipient inbound;
    private final PacketRecipient outbound;

    PacketDirection(PacketRecipient inbound, PacketRecipient outbound) {
        this.inbound = inbound;
        this.outbound = outbound;
    }
}
