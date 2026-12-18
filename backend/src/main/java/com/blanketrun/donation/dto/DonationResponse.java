package com.blanketrun.donation.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DonationResponse(
        UUID id,
        UUID collectionPointId,
        String collectionPointName,
        UUID recordedById,
        String recordedByName,
        String donorName,
        String donorPhone,
        String notes,
        Instant receivedAt,
        List<DonationItemResponse> items,
        Instant createdAt
) {
}
