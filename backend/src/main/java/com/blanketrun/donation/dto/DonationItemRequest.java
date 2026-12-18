package com.blanketrun.donation.dto;

import com.blanketrun.inventory.entity.ItemCondition;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record DonationItemRequest(
        @NotNull(message = "Category ID is required")
        UUID categoryId,

        @NotBlank(message = "Item name is required")
        @Size(max = 150)
        String itemName,

        @Size(max = 40)
        String size,

        @NotNull(message = "Condition is required")
        ItemCondition condition,

        @Min(value = 1, message = "Quantity must be at least 1")
        int quantity,

        @Size(max = 500)
        String photoUrl
) {
}
