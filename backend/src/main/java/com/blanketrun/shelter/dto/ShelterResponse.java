package com.blanketrun.shelter.dto;

import java.time.Instant;
import java.util.UUID;

public record ShelterResponse(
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
        int capacity,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
