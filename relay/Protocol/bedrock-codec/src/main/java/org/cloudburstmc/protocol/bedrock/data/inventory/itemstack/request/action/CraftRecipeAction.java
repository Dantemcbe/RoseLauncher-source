package org.cloudburstmc.protocol.bedrock.data.inventory.itemstack.request.action;

import lombok.Value;







@Value
public class CraftRecipeAction implements RecipeItemStackRequestAction {
    int recipeNetworkId;



    int numberOfRequestedCrafts;

    @Override
    public ItemStackRequestActionType getType() {
        return ItemStackRequestActionType.CRAFT_RECIPE;
    }
}
