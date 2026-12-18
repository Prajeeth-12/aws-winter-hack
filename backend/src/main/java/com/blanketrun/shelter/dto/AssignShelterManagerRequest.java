package com.blanketrun.shelter.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AssignShelterManagerRequest(
        @NotNull(message = "Manager ID is required")
        UUID managerId
) {
}
