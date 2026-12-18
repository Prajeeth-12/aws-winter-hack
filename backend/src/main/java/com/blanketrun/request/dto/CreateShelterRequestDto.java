package com.blanketrun.request.dto;

import com.blanketrun.request.entity.RequestPriority;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public record CreateShelterRequestDto(
        @NotNull(message = "Shelter ID is required")
        UUID shelterId,

        @NotNull(message = "Category ID is required")
        UUID categoryId,

        @Min(value = 1, message = "Requested quantity must be at least 1")
        int requestedQuantity,

        @NotNull(message = "Priority is required")
        RequestPriority priority,

        Instant neededBy,

        @Size(max = 500)
        String notes
) {
}
