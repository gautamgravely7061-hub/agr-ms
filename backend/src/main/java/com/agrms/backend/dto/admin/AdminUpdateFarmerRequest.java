package com.agrms.backend.dto.admin;

import com.agrms.backend.entity.enums.AccountStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AdminUpdateFarmerRequest(
        @NotBlank(message = "Full name is required")
        @Size(max = 150)
        String fullName,

        @Size(max = 30) String phone,
        @Size(max = 100) String district,
        @Size(max = 100) String state,
        @Size(max = 100) String country,

        @NotNull(message = "Account status is required")
        AccountStatus status,

        boolean emailVerified) {}
