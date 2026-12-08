package com.glowstudio.backend.dto;

import jakarta.validation.constraints.*;

import java.util.List;

public record StylistRequest(

    @NotBlank(message = "Stylist name is required")
    @Size(max = 100)
    String name,

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email address")
    @Size(max = 254)
    String email,

    @NotBlank(message = "Phone number is required")
    @Pattern(
        regexp = "^[0-9]{10}$",
        message = "Phone number must contain 10 digits"
    )
    String phone,

    @NotNull(message = "Service IDs are required")
    List<@NotBlank String> serviceIds,

    @NotNull(message = "Active status is required")
    Boolean active

) {
}