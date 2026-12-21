package com.agrms.backend.dto.auth;

import com.agrms.backend.entity.enums.UserRole;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInMs,
        UserSummary user) {

    public record UserSummary(Long id, String email, UserRole role, String fullName) {}
}
