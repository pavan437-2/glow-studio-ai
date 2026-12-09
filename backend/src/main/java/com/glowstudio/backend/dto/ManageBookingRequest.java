package com.glowstudio.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ManageBookingRequest(

        @NotBlank(
                message = "Management token is required"
        )
        @Size(min = 43, max = 43)
        String managementToken

) {
}