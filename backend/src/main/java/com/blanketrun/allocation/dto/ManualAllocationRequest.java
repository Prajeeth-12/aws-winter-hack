package com.blanketrun.allocation.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ManualAllocationRequest(
        @NotNull(message = "Shelter request ID is required")
        UUID shelterRequestId,

        @NotNull(message = "Inventory stock ID is required")
        UUID inventoryStockId,

        @Min(value = 1, message = "Quantity must be at least 1")
        int quantity
) {
}
