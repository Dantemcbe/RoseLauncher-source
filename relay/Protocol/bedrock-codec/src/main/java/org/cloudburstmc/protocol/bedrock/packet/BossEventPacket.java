package org.cloudburstmc.protocol.bedrock.packet;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.cloudburstmc.protocol.common.PacketSignal;

@Data
@EqualsAndHashCode(doNotUseGetters = true)
@ToString(doNotUseGetters = true)
public class BossEventPacket implements BedrockPacket {
    private long bossUniqueEntityId;
    private Action action;



    private long playerUniqueEntityId;
    private CharSequence title = "";
    private CharSequence filteredTitle = "";
    private float healthPercentage;



    private int darkenSky;
    private int color;                                                          
    private int overlay;                                                       

    @Override
    public final PacketSignal handle(BedrockPacketHandler handler) {
        return handler.handle(this);
    }

    public BedrockPacketType getPacketType() {
        return BedrockPacketType.BOSS_EVENT;
    }

    public enum Action {



        CREATE,



        REGISTER_PLAYER,



        REMOVE,



        UNREGISTER_PLAYER,



        UPDATE_PERCENTAGE,



        UPDATE_NAME,



        UPDATE_PROPERTIES,



        UPDATE_STYLE,
        QUERY
    }

    @Override
    public BossEventPacket clone() {
        try {
            return (BossEventPacket) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    public String getTitle() {
        return getTitle(String.class);
    }

    public <T extends CharSequence> T getTitle(Class<T> type) {
        return type.cast(title);
    }

    public String getFilteredTitle() {
        return getFilteredTitle(String.class);
    }

    public <T extends CharSequence> T getFilteredTitle(Class<T> type) {
        return type.cast(filteredTitle);
    }
}

