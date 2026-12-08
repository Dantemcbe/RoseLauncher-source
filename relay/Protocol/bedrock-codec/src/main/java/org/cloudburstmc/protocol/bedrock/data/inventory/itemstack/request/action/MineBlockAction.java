package org.cloudburstmc.protocol.bedrock.data.inventory.itemstack.request.action;

import lombok.Value;




@Value
public class MineBlockAction implements ItemStackRequestAction {
    int hotbarSlot;
    int predictedDurability;
    int stackNetworkId;

    @Override
    public ItemStackRequestActionType getType() {
        return ItemStackRequestActionType.MINE_BLOCK;
    }

}
