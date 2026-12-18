package com.blanketrun.inventory.dto;

import com.blanketrun.inventory.entity.InventoryEventType;
import java.time.Instant;
import java.util.UUID;

public record InventoryEventResponse(
        UUID id,
        UUID inventoryStockId,
        InventoryEventType eventType,
        int quantityDelta,
        int resultingTotal,
        int resultingReserved,
        int resultingAvailable,
        String referenceType,
        UUID referenceId,
        UUID performedById,
        String performedByName,
        String notes,
        Instant createdAt
) {
}
