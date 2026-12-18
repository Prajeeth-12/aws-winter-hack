package com.blanketrun.request.dto;

import com.blanketrun.request.entity.RequestPriority;
import com.blanketrun.request.entity.RequestStatus;
import java.time.Instant;
import java.util.UUID;

public record ShelterRequestResponse(
        UUID id,
        UUID shelterId,
        String shelterName,
        UUID requestedById,
        String requestedByName,
        UUID categoryId,
        String categoryCode,
        String categoryName,
        int requestedQuantity,
        int allocatedQuantity,
        int remainingQuantity,
        RequestPriority priority,
        RequestStatus status,
        Instant neededBy,
        String notes,
        Instant createdAt,
        Instant updatedAt
) {
}
