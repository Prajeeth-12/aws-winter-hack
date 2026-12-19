package com.blanketrun.request.dto;

import com.blanketrun.request.entity.RequestPriority;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record UpdateShelterRequestDto(
        @Min(value = 1, message = "Requested quantity must be at least 1")
        Integer requestedQuantity,

        RequestPriority priority,

        Instant neededBy,

        @Size(max = 500, message = "Notes must be at most 500 characters")
        String notes
) {
}
