package com.blanketrun.collection.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AssignManagerRequest(
        @NotNull(message = "Manager ID is required")
        UUID managerId
) {
}
