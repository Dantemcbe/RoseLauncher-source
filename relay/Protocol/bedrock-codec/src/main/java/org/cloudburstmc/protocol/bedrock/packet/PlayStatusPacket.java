package org.cloudburstmc.protocol.bedrock.packet;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.cloudburstmc.protocol.common.PacketSignal;

@Data
@EqualsAndHashCode(doNotUseGetters = true)
@ToString(doNotUseGetters = true)
public class PlayStatusPacket implements BedrockPacket {
    private Status status;

    @Override
    public final PacketSignal handle(BedrockPacketHandler handler) {
        return handler.handle(this);
    }

    public BedrockPacketType getPacketType() {
        return BedrockPacketType.PLAY_STATUS;
    }

    public enum Status {




        LOGIN_SUCCESS,




        LOGIN_FAILED_CLIENT_OLD,




        LOGIN_FAILED_SERVER_OLD,




        PLAYER_SPAWN,

        LOGIN_FAILED_INVALID_TENANT,




        LOGIN_FAILED_EDITION_MISMATCH_EDU_TO_VANILLA,




        LOGIN_FAILED_EDITION_MISMATCH_VANILLA_TO_EDU,




        FAILED_SERVER_FULL_SUB_CLIENT,

        EDITOR_TO_VANILLA_MISMATCH,

        VANILLA_TO_EDITOR_MISMATCH
    }

    @Override
    public PlayStatusPacket clone() {
        try {
            return (PlayStatusPacket) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }
}

