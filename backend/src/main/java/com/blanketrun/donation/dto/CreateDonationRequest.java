package com.blanketrun.donation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CreateDonationRequest(
        @NotNull(message = "Collection point ID is required")
        UUID collectionPointId,

        @Size(max = 150)
        String donorName,

        @Size(max = 30)
        String donorPhone,

        @Size(max = 500)
        String notes,

        Instant receivedAt,

        @NotEmpty(message = "At least one donation item is required")
        @Valid
        List<DonationItemRequest> items
) {
}
