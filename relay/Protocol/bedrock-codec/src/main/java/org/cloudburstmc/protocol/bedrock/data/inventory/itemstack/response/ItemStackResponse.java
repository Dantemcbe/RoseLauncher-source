package org.cloudburstmc.protocol.bedrock.data.inventory.itemstack.response;

import lombok.ToString;
import lombok.Value;
import org.cloudburstmc.protocol.bedrock.data.inventory.itemstack.request.ItemStackRequest;

import java.util.List;





@Value
public class ItemStackResponse {







    @ToString.Exclude
    @Deprecated
    boolean success;




    ItemStackResponseStatus result;





    int requestId;





    List<ItemStackResponseContainer> containers;

    @Deprecated
    public ItemStackResponse(boolean success, int requestId, List<ItemStackResponseContainer> containers) {
        this.success = success;
        this.requestId = requestId;
        this.containers = containers;
        this.result = success ? ItemStackResponseStatus.OK : ItemStackResponseStatus.ERROR;
    }

    public ItemStackResponse(ItemStackResponseStatus result, int requestId, List<ItemStackResponseContainer> containers) {
        this.result = result;
        this.requestId = requestId;
        this.containers = containers;
        this.success = false;
    }
}
