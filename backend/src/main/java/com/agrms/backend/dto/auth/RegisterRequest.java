package com.agrms.backend.dto.auth;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record RegisterRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 3, max = 150, message = "Full name must be between 3 and 150 characters")
        @Pattern(regexp = "^[A-Za-z ]+$", message = "Full name must contain only alphabets and spaces")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email address")
        @Pattern(
                regexp = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$",
                message = "Enter a valid email address")
        @Size(max = 190, message = "Email must not exceed 190 characters")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
        @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s]).{8,100}$",
                message = "Password must include uppercase, lowercase, number, and special character")
        String password,

        @NotBlank(message = "Confirm password is required")
        String confirmPassword,

        @NotBlank(message = "Phone number is required")
        @Pattern(
                regexp = "^[6-9][0-9]{9}$",
                message = "Enter a valid 10-digit Indian mobile number")
        String phone,

        @NotBlank(message = "Address is required")
        @Size(min = 5, max = 255, message = "Address must be between 5 and 255 characters")
        String addressLine,

        @Size(max = 100)
        String district,

        @Size(max = 100)
        String state,

        @Size(max = 100)
        String country,

        BigDecimal latitude,
        BigDecimal longitude) {

    public RegisterRequest {
        fullName = trimOrNull(fullName);
        email = trimOrNull(email);
        phone = trimOrNull(phone);
        addressLine = trimOrNull(addressLine);
        district = trimOrNull(district);
        state = trimOrNull(state);
        country = trimOrNull(country);
    }

    @AssertTrue(message = "Passwords do not match")
    public boolean isConfirmPassword() {
        if (confirmPassword == null || confirmPassword.isBlank()) {
            return true;
        }
        return password != null && password.equals(confirmPassword);
    }

    private static String trimOrNull(String value) {
        return value == null ? null : value.trim();
    }
}
