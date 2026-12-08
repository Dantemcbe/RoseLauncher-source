package org.cloudburstmc.protocol.bedrock.data;

import lombok.Builder;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(fluent = true)
@Builder(builderClassName = "Builder", toBuilder = true)
public class EncodingSettings {






    public static final EncodingSettings DEFAULT = EncodingSettings.builder()
            .maxListSize(1536)
            .maxByteArraySize(1024 * 1024)       
            .maxNetworkNBTSize(1024 * 1024 * 512)         
            .maxItemNBTSize(1024 * 100)         
            .maxStringLength(1024 * 32)        
            .maxGeometryDataSize(1024 * 512)
            .maxItemStackTagLength(64)
            .maxInventoryActionsOrRequests(100)
            .build();






    public static final EncodingSettings CLIENT = EncodingSettings.builder()
            .maxListSize(10240)
            .maxByteArraySize(1024 * 1024 * 20)        
            .maxNetworkNBTSize(1024 * 1024 * 10)        
            .maxItemNBTSize(1024 * 1024 * 5)       
            .maxStringLength(1024 * 1024 * 2)       
            .maxGeometryDataSize(1024 * 512)
            .maxItemStackTagLength(64)
            .maxInventoryActionsOrRequests(100)
            .build();






    public static final EncodingSettings SERVER = EncodingSettings.builder()
            .maxListSize(1024)
            .maxByteArraySize(1024 * 512)         
            .maxNetworkNBTSize(1024 * 512)         
            .maxItemNBTSize(1024 * 100)         
            .maxStringLength(1024 * 32)        
            .maxGeometryDataSize(1024 * 256)
            .maxItemStackTagLength(64)
            .maxInventoryActionsOrRequests(100)
            .build();







    public static final EncodingSettings UNLIMITED = EncodingSettings.builder()
            .maxListSize(-1)
            .maxByteArraySize(-1)
            .maxNetworkNBTSize(-1)
            .maxItemNBTSize(-1)
            .maxStringLength(-1)
            .maxItemStackTagLength(-1)
            .maxGeometryDataSize(-1)
            .maxInventoryActionsOrRequests(-1)
            .build();

    private final int maxListSize;
    private final int maxByteArraySize;
    private final int maxNetworkNBTSize;
    private final int maxItemNBTSize;
    private final int maxStringLength;
    private final int maxItemStackTagLength;
    private final int maxGeometryDataSize;
    private final int maxInventoryActionsOrRequests;
}
