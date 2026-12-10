package com.glowstudio.backend.dto;

import com.glowstudio.backend.model.HandoverReason;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateHandoverRequest(

        @NotBlank
        @Size(max = 100)
        String sessionId,

        @NotBlank(message = "Customer name is required")
        @Size(max = 100)
        String customerName,

        @NotBlank(message = "Phone number is required")
        @Pattern(
                regexp = "^\\+?[0-9]{10,15}$",
                message = "Enter a valid phone number"
        )
        String customerPhone,

        @Email(message = "Enter a valid email address")
        @Size(max = 254)
        String customerEmail,

        @NotNull(message = "Handover reason is required")
        HandoverReason reason,

        @NotBlank(message = "Please describe your issue")
        @Size(min = 5, max = 1000)
        String summary,

        @AssertTrue(
                message = "Customer consent is required"
        )
        boolean consent

) {
}
