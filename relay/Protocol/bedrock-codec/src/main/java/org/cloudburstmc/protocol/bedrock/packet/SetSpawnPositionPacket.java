package org.cloudburstmc.protocol.bedrock.packet;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.cloudburstmc.math.vector.Vector3i;
import org.cloudburstmc.protocol.common.PacketSignal;

@Data
@EqualsAndHashCode(doNotUseGetters = true)
@ToString(doNotUseGetters = true)
public class SetSpawnPositionPacket implements BedrockPacket {



    private Type spawnType;



    private Vector3i blockPosition;




    private int dimensionId;



    private Vector3i spawnPosition = Vector3i.from(-2147483648, -2147483648, -2147483648);

    @Deprecated
    private boolean spawnForced;

    @Override
    public final PacketSignal handle(BedrockPacketHandler handler) {
        return handler.handle(this);
    }

    public BedrockPacketType getPacketType() {
        return BedrockPacketType.SET_SPAWN_POSITION;
    }

    public enum Type {
        PLAYER_SPAWN,
        WORLD_SPAWN
    }

    @Override
    public SetSpawnPositionPacket clone() {
        try {
            return (SetSpawnPositionPacket) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }
}

