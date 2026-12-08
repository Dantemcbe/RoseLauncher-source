package org.cloudburstmc.protocol.bedrock.data.inventory.itemstack.response;

import lombok.*;




@Data
@NoArgsConstructor
@AllArgsConstructor
public class ItemStackResponseSlot {
    private int slot;
    private int hotbarSlot;
    private int count;




    private int stackNetworkId;






    private @NonNull String customName;




    private int durabilityCorrection;



    private String filteredCustomName = "";
}