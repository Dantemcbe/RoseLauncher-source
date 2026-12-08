package org.cloudburstmc.protocol.bedrock.data.inventory.itemstack.request;

import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.cloudburstmc.protocol.bedrock.data.inventory.itemstack.request.action.ItemStackRequestAction;







@Value
@RequiredArgsConstructor
public class ItemStackRequest {




    int requestId;





    ItemStackRequestAction[] actions;






    String[] filterStrings;




    TextProcessingEventOrigin textProcessingEventOrigin;

    public ItemStackRequest(int requestId, ItemStackRequestAction[] actions, String[] filterStrings) {
        this(requestId, actions, filterStrings, TextProcessingEventOrigin.BLOCK_ENTITY_DATA_TEXT);
    }
}
