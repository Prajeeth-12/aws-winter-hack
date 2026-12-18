package com.blanketrun.collection.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateCollectionPointStatusRequest(
        @NotNull(message = "Active status is required")
        Boolean active
) {
}
