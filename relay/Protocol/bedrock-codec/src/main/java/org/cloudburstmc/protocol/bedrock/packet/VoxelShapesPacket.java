package org.cloudburstmc.protocol.bedrock.packet;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.cloudburstmc.protocol.bedrock.data.SerializableVoxelShape;
import org.cloudburstmc.protocol.common.PacketSignal;

import java.util.List;
import java.util.Map;







@Data
@EqualsAndHashCode(doNotUseGetters = true)
@ToString(doNotUseGetters = true)
public class VoxelShapesPacket implements BedrockPacket {

    private List<SerializableVoxelShape> shapes;
    private Map<String, Integer> nameMap;



    private int customShapeCount;

    @Override
    public final PacketSignal handle(BedrockPacketHandler handler) {
        return handler.handle(this);
    }

    public BedrockPacketType getPacketType() {
        return BedrockPacketType.VOXEL_SHAPES;
    }

    @Override
    public VoxelShapesPacket clone() {
        try {
            return (VoxelShapesPacket) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }
}
