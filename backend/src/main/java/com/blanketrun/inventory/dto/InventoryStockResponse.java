package com.blanketrun.inventory.dto;

import com.blanketrun.inventory.entity.ItemCondition;
import java.time.Instant;
import java.util.UUID;

public record InventoryStockResponse(
        UUID id,
        UUID collectionPointId,
        String collectionPointName,
        UUID categoryId,
        String categoryCode,
        String categoryName,
        ItemCondition condition,
        int totalQuantity,
        int reservedQuantity,
        int availableQuantity,
        boolean allocatable,
        Instant updatedAt
) {
}
