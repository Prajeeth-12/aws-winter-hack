package com.blanketrun.allocation.dto;

import com.blanketrun.allocation.entity.AllocationStatus;
import java.time.Instant;
import java.util.UUID;

public record AllocationResponse(
        UUID id,
        UUID shelterRequestId,
        UUID shelterId,
        String shelterName,
        UUID collectionPointId,
        String collectionPointName,
        UUID inventoryStockId,
        String categoryCode,
        int allocatedQuantity,
        double distanceKm,
        AllocationStatus status,
        UUID allocatedById,
        String allocatedByName,
        Instant createdAt,
        Instant updatedAt
) {
}
