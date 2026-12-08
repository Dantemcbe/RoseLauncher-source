package org.cloudburstmc.protocol.bedrock.data.inventory.itemstack.request.action;

import lombok.Value;
import org.cloudburstmc.protocol.bedrock.data.inventory.ItemData;







@Value
public class CraftResultsDeprecatedAction implements ItemStackRequestAction {
    ItemData[] resultItems;
    int timesCrafted;

    @Override
    public ItemStackRequestActionType getType() {
        return ItemStackRequestActionType.CRAFT_RESULTS_DEPRECATED;
    }
}
