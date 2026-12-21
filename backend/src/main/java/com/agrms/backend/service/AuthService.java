package com.agrms.backend.service;

import com.agrms.backend.dto.auth.*;
import com.agrms.backend.entity.FarmerProfileEntity;
import com.agrms.backend.entity.PasswordResetTokenEntity;
import com.agrms.backend.entity.RefreshTokenEntity;
import com.agrms.backend.entity.UserEntity;
import com.agrms.backend.entity.enums.AccountStatus;
import com.agrms.backend.entity.enums.UserRole;
import com.agrms.backend.exception.DuplicateResourceException;
import com.agrms.backend.exception.InvalidCredentialsException;
import com.agrms.backend.exception.InvalidTokenException;
import com.agrms.backend.repository.FarmerProfileRepository;
import com.agrms.backend.repository.PasswordResetTokenRepository;
import com.agrms.backend.repository.RefreshTokenRepository;
import com.agrms.backend.repository.UserRepository;
import com.agrms.backend.security.JwtService;
import com.agrms.backend.security.TokenHashUtil;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final String GENERIC_LOGIN_ERROR = "Invalid email or password.";
    private static final String GENERIC_RESET_REQUEST_MESSAGE =
            "If an active account matches that email, password reset instructions have been issued.";

    private final UserRepository userRepository;
    private final FarmerProfileRepository farmerProfileRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final MailService mailService;
    private final AuditService auditService;
    private final long refreshTokenExpirationMs;
    private final String mailMode;

    public AuthService(
            UserRepository userRepository,
            FarmerProfileRepository farmerProfileRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            MailService mailService,
            AuditService auditService,
            @Value("${app.auth.refresh-token-expiration-ms}") long refreshTokenExpirationMs,
            @Value("${app.mail.mode:dev-log}") String mailMode) {
        this.userRepository = userRepository;
        this.farmerProfileRepository = farmerProfileRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.mailService = mailService;
        this.auditService = auditService;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
        this.mailMode = mailMode;
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse checkAvailability(String email, String phone) {
        boolean emailRegistered = false;
        if (email != null && !email.isBlank()) {
            emailRegistered = userRepository.existsByEmailIgnoreCase(email.trim().toLowerCase());
        }
        boolean phoneRegistered = false;
        if (phone != null && !phone.isBlank()) {
            phoneRegistered = farmerProfileRepository.existsByPhone(phone.trim());
        }
        return new AvailabilityResponse(emailRegistered, phoneRegistered);
    }

    @Transactional
    public AuthResponse registerFarmer(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException(
                    "An account with this email is already registered.", "email");
        }

        String normalizedPhone = request.phone().trim();
        if (farmerProfileRepository.existsByPhone(normalizedPhone)) {
            throw new DuplicateResourceException(
                    "An account with this phone number is already registered.", "phone");
        }

        if (!request.password().equals(request.confirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match.");
        }

        UserEntity user = new UserEntity();
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(UserRole.FARMER);
        user.setStatus(AccountStatus.ACTIVE);
        user.setEmailVerified(false);
        user = userRepository.save(user);

        FarmerProfileEntity profile = new FarmerProfileEntity();
        profile.setUser(user);
        profile.setFullName(request.fullName().trim());
        profile.setPhone(normalizedPhone);
        profile.setAddressLine(request.addressLine().trim());
        profile.setDistrict(trimToNull(request.district()));
        profile.setState(trimToNull(request.state()));
        profile.setCountry(
                request.country() != null && !request.country().isBlank()
                        ? request.country().trim()
                        : "India");
        profile.setLatitude(request.latitude());
        profile.setLongitude(request.longitude());
        farmerProfileRepository.save(profile);

        auditService.record(user, "FARMER_REGISTER", "USER", String.valueOf(user.getId()), null);
        return issueTokens(user, profile.getFullName());
    }

    @Transactional
    public AuthResponse login(LoginRequest request, UserRole expectedRole) {
        String normalizedEmail = request.email().trim().toLowerCase();
        UserEntity user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new InvalidCredentialsException(GENERIC_LOGIN_ERROR));

        if (user.getRole() != expectedRole
                || user.getStatus() != AccountStatus.ACTIVE
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException(GENERIC_LOGIN_ERROR);
        }

        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        String displayName = resolveDisplayName(user);
        auditService.record(user, "USER_LOGIN", "USER", String.valueOf(user.getId()), null);
        return issueTokens(user, displayName);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        String rawToken = request.refreshToken().trim();
        RefreshTokenEntity existing = refreshTokenRepository
                .findByTokenHash(TokenHashUtil.sha256Hex(rawToken))
                .orElseThrow(() -> new InvalidCredentialsException("Invalid or expired refresh token."));

        Instant now = Instant.now();
        if (existing.getRevokedAt() != null || existing.getExpiresAt().isBefore(now)) {
            throw new InvalidCredentialsException("Invalid or expired refresh token.");
        }

        UserEntity user = existing.getUser();
        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw new InvalidCredentialsException("Account is not active.");
        }

        existing.setRevokedAt(now);
        refreshTokenRepository.save(existing);

        return issueTokens(user, resolveDisplayName(user));
    }

    @Transactional
    public MessageResponse logout(LogoutRequest request, Long authenticatedUserId) {
        Instant now = Instant.now();
        if (request != null && request.refreshToken() != null && !request.refreshToken().isBlank()) {
            refreshTokenRepository
                    .findByTokenHash(TokenHashUtil.sha256Hex(request.refreshToken().trim()))
                    .ifPresent(token -> {
                        if (authenticatedUserId == null || token.getUser().getId().equals(authenticatedUserId)) {
                            token.setRevokedAt(now);
                            refreshTokenRepository.save(token);
                        }
                    });
        } else if (authenticatedUserId != null) {
            refreshTokenRepository.revokeAllActiveByUserId(authenticatedUserId, now);
        }
        return new MessageResponse("Logged out successfully.");
    }

    @Transactional
    public MessageResponse forgotPassword(ForgotPasswordRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        UserEntity user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
        if (user == null || user.getStatus() != AccountStatus.ACTIVE) {
            return new MessageResponse(GENERIC_RESET_REQUEST_MESSAGE);
        }

        Instant now = Instant.now();
        passwordResetTokenRepository.invalidateActiveTokensForUser(user.getId(), now);

        String rawResetToken = TokenHashUtil.generateOpaqueToken();
        PasswordResetTokenEntity resetEntity = new PasswordResetTokenEntity();
        resetEntity.setUser(user);
        resetEntity.setTokenHash(TokenHashUtil.sha256Hex(rawResetToken));
        resetEntity.setExpiresAt(now.plus(15, ChronoUnit.MINUTES));
        passwordResetTokenRepository.save(resetEntity);

        mailService.sendPasswordResetInstructions(user.getEmail(), rawResetToken);
        auditService.record(user, "PASSWORD_RESET_REQUEST", "USER", String.valueOf(user.getId()), null);

        if ("dev-log".equalsIgnoreCase(mailMode)) {
            return new MessageResponse(
                    "Reset token generated successfully. Check the backend console in development mode.");
        }
        return new MessageResponse(
                "Password reset instructions have been sent to your registered email address.");
    }

    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest request) {
        String rawToken = request.token().trim();
        PasswordResetTokenEntity resetEntity = passwordResetTokenRepository
                .findByTokenHash(TokenHashUtil.sha256Hex(rawToken))
                .orElseThrow(() -> new InvalidTokenException("Invalid or expired password reset token."));

        Instant now = Instant.now();
        if (resetEntity.getUsedAt() != null || resetEntity.getExpiresAt().isBefore(now)) {
            throw new InvalidTokenException("Invalid or expired password reset token.");
        }

        UserEntity user = resetEntity.getUser();
        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw new InvalidTokenException("Invalid or expired password reset token.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        resetEntity.setUsedAt(now);
        passwordResetTokenRepository.save(resetEntity);

        refreshTokenRepository.revokeAllActiveByUserId(user.getId(), now);
        auditService.record(user, "PASSWORD_RESET_COMPLETE", "USER", String.valueOf(user.getId()), null);

        return new MessageResponse("Password has been reset successfully.");
    }

    private AuthResponse issueTokens(UserEntity user, String displayName) {
        String accessToken = jwtService.generateAccessToken(user);
        String rawRefreshToken = TokenHashUtil.generateOpaqueToken();

        RefreshTokenEntity refreshEntity = new RefreshTokenEntity();
        refreshEntity.setUser(user);
        refreshEntity.setTokenHash(TokenHashUtil.sha256Hex(rawRefreshToken));
        refreshEntity.setExpiresAt(Instant.now().plusMillis(refreshTokenExpirationMs));
        refreshTokenRepository.save(refreshEntity);

        return new AuthResponse(
                accessToken,
                rawRefreshToken,
                "Bearer",
                jwtService.getAccessTokenExpirationMs(),
                new AuthResponse.UserSummary(user.getId(), user.getEmail(), user.getRole(), displayName));
    }

    private String resolveDisplayName(UserEntity user) {
        if (user.getRole() == UserRole.ADMIN) {
            return "Administrator";
        }
        return farmerProfileRepository.findByUserId(user.getId())
                .map(FarmerProfileEntity::getFullName)
                .orElse("Farmer");
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
