package com.glowstudio.backend.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ServiceRequest(

    @NotBlank(message = "Service name is required")
    @Size(max = 100)
    String name,

    @Size(max = 500)
    String description,

    @NotNull(message = "Duration is required")
    @Min(value = 15, message = "Minimum duration is 15 minutes")
    @Max(value = 480, message = "Maximum duration is 480 minutes")
    Integer durationMinutes,

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.0", inclusive = false,
                message = "Price must be greater than zero")
    @Digits(integer = 8, fraction = 2)
    BigDecimal price,

    @NotNull(message = "Active status is required")
    Boolean active

) {
}