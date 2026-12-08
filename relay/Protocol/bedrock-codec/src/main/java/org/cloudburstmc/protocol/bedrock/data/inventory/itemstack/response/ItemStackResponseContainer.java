package org.cloudburstmc.protocol.bedrock.data.inventory.itemstack.response;

import lombok.Value;
import org.cloudburstmc.protocol.bedrock.data.inventory.ContainerSlotType;
import org.cloudburstmc.protocol.bedrock.data.inventory.FullContainerName;

import java.util.List;




@Value
public class ItemStackResponseContainer {





    ContainerSlotType container;




    List<ItemStackResponseSlot> items;




    FullContainerName containerName;
}
