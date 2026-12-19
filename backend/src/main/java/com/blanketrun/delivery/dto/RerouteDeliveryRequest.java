package com.blanketrun.delivery.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record RerouteDeliveryRequest(
        @NotNull(message = "Target shelter request ID is required")
        UUID targetShelterRequestId,

        @Size(max = 500, message = "Reason must be at most 500 characters")
        String reason
) {
}
