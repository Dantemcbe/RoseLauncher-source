package org.cloudburstmc.protocol.bedrock.data.inventory.itemstack.request.action;

import lombok.Value;
import org.cloudburstmc.protocol.bedrock.data.inventory.descriptor.ItemDescriptorWithCount;

import java.util.List;





@Value
public class AutoCraftRecipeAction implements RecipeItemStackRequestAction {
    int recipeNetworkId;




    int timesCrafted;




    List<ItemDescriptorWithCount> ingredients;




    int numberOfRequestedCrafts;

    @Override
    public ItemStackRequestActionType getType() {
        return ItemStackRequestActionType.CRAFT_RECIPE_AUTO;
    }
}
