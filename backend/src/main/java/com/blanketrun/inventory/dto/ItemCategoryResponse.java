package com.blanketrun.inventory.dto;

import java.util.UUID;

public record ItemCategoryResponse(
        UUID id,
        String code,
        String name,
        String unit,
        String description,
        boolean active
) {
}
