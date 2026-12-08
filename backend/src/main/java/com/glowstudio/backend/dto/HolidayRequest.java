package com.glowstudio.backend.dto;

import jakarta.validation.constraints.*;

public record HolidayRequest(

    @NotBlank(message = "Holiday date is required")
    @Pattern(
        regexp = "\\d{4}-\\d{2}-\\d{2}",
        message = "Date must use yyyy-MM-dd format"
    )
    String date,

    @NotBlank(message = "Holiday reason is required")
    @Size(max = 200)
    String reason,

    String stylistId

) {
}