package com.blanketrun.delivery.dto;

import jakarta.validation.constraints.Size;

public record ConfirmDeliveryRequest(
        @Size(max = 500)
        String confirmationNotes
) {
}
