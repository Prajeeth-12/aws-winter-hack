package com.blanketrun.shelter.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateShelterStatusRequest(
        @NotNull(message = "Active status is required")
        Boolean active
) {
}
