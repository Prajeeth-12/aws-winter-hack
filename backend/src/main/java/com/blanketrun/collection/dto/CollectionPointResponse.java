package com.blanketrun.collection.dto;

import java.time.Instant;
import java.util.UUID;

public record CollectionPointResponse(
        UUID id,
        String name,
        String address,
        String city,
        String state,
        String postalCode,
        double latitude,
        double longitude,
        UUID managerId,
        String managerName,
        int capacityUnits,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
