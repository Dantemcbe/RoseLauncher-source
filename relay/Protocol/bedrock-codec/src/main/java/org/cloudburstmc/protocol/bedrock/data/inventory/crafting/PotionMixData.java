package org.cloudburstmc.protocol.bedrock.data.inventory.crafting;

import lombok.Value;




@Value
public class PotionMixData {

    private final int inputId;
    private final int inputMeta;


    private final int reagentId;
    private final int reagentMeta;


    private final int outputId;
    private final int outputMeta;
}
