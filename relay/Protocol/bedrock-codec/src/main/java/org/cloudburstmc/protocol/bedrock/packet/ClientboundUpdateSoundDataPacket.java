package org.cloudburstmc.protocol.bedrock.packet;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.cloudburstmc.protocol.bedrock.data.sound.*;
import org.cloudburstmc.protocol.common.PacketSignal;






@Data
@EqualsAndHashCode(doNotUseGetters = true)
@ToString(doNotUseGetters = true)
public class ClientboundUpdateSoundDataPacket implements BedrockPacket {

    private long serverSoundHandle;



    private String type;



    @Nullable
    private FadeSoundData fade;



    @Nullable
    private PauseSoundData pause;



    @Nullable
    private ResumeSoundData resume;



    @Nullable
    private SeekToSoundData seekTo;



    @Nullable
    private SetPitchSoundData pitch;



    @Nullable
    private SetVolumeSoundData volume;



    @Nullable
    private StopSoundData stop;

    @Override
    public PacketSignal handle(BedrockPacketHandler handler) {
        return handler.handle(this);
    }

    @Override
    public BedrockPacketType getPacketType() {
        return BedrockPacketType.CLIENTBOUND_UPDATE_SOUND_DATA;
    }

    @Override
    public BedrockPacket clone() {
        try {
            return (ClientboundUpdateSoundDataPacket) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }
}
