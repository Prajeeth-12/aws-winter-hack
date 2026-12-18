package com.blanketrun.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateItemCategoryRequest(
        @NotBlank(message = "Category code is required")
        @Size(max = 50)
        String code,

        @NotBlank(message = "Category name is required")
        @Size(max = 100)
        String name,

        @NotBlank(message = "Unit is required")
        @Size(max = 30)
        String unit,

        @Size(max = 255)
        String description
) {
}
