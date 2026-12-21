package com.agrms.backend.dto.profile;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record UpdateProfileRequest(
        @NotBlank(message = "Full name is required")
        @Size(max = 150)
        String fullName,

        @Size(max = 30)
        String phone,

        @Size(max = 255)
        String addressLine,

        @Size(max = 100)
        String district,

        @Size(max = 100)
        String state,

        @Size(max = 100)
        String country,

        @DecimalMin(value = "-90.0", message = "Latitude must be >= -90")
        @DecimalMax(value = "90.0", message = "Latitude must be <= 90")
        BigDecimal latitude,

        @DecimalMin(value = "-180.0", message = "Longitude must be >= -180")
        @DecimalMax(value = "180.0", message = "Longitude must be <= 180")
        BigDecimal longitude,

        @Size(max = 30)
        String primaryLanguage) {}
