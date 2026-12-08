package org.cloudburstmc.protocol.bedrock.data.inventory.itemstack.request;

import lombok.Value;
import org.cloudburstmc.protocol.bedrock.data.inventory.ContainerSlotType;
import org.cloudburstmc.protocol.bedrock.data.inventory.FullContainerName;




@Value
public class ItemStackRequestSlotData {





    ContainerSlotType container;




    int slot;






    int stackNetworkId;




    FullContainerName containerName;
}
