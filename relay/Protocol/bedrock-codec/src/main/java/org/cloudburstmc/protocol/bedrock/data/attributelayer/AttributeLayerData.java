package org.cloudburstmc.protocol.bedrock.data.attributelayer;

import lombok.Value;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.List;

@Value
public class AttributeLayerData {

    String layerName;



    @Nullable
    String noiseName;
    int dimension;
    AttributeLayerSettings settings;
    List<EnvironmentAttributeData> attributes;
}
