package org.cloudburstmc.protocol.bedrock.data;

import lombok.Value;
import org.checkerframework.checker.nullness.qual.Nullable;

@Value
public class PresenceConfiguration {

    @Nullable               
    @Deprecated               
    String experienceName;
    @Nullable               
    @Deprecated               
    String worldName;



    String richPresenceId;
}
