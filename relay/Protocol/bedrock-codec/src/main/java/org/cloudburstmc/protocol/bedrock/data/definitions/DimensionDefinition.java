package org.cloudburstmc.protocol.bedrock.data.definitions;

import lombok.Value;

import java.util.UUID;

@Value
public class DimensionDefinition {
    String id;
    int maximumHeight;
    int minimumHeight;
    int generatorType;



    int dimensionType;



    UUID packId;



    String defaultBiome;
}
