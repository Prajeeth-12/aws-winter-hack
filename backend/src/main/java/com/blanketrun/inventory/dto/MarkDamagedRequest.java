package com.blanketrun.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record MarkDamagedRequest(
        @Min(value = 1, message = "Quantity must be at least 1")
        int quantity,

        @Size(max = 500)
        String notes
) {
}
