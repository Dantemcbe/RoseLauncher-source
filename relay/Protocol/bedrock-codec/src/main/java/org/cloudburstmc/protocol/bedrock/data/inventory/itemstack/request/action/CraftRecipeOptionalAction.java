package org.cloudburstmc.protocol.bedrock.data.inventory.itemstack.request.action;

import lombok.Value;




@Value
public class CraftRecipeOptionalAction implements ItemStackRequestAction {



    int recipeNetworkId;



    int filteredStringIndex;

    @Override
    public ItemStackRequestActionType getType() {
        return ItemStackRequestActionType.CRAFT_RECIPE_OPTIONAL;
    }
}
