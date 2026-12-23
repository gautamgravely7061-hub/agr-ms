package com.agrms.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.agrms.backend.config.AdminBootstrapRunner;
import com.agrms.backend.entity.PasswordResetTokenEntity;
import com.agrms.backend.entity.UserEntity;
import com.agrms.backend.entity.enums.AccountStatus;
import com.agrms.backend.entity.enums.UserRole;
import com.agrms.backend.repository.PasswordResetTokenRepository;
import com.agrms.backend.repository.UserRepository;
import com.agrms.backend.security.AuthRateLimitFilter;
import com.agrms.backend.security.TokenHashUtil;
import com.agrms.backend.service.SmtpMailService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndAuthorizationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void farmerRegisterLoginProfileAndAdminIsolationWorkEndToEnd() throws Exception {
        String email = "farmer." + UUID.randomUUID() + "@example.com";
        String registerJson = """
                {
                  "fullName": "Asha Patil",
                  "email": "%s",
                  "password": "StrongPass#2026",
                  "confirmPassword": "StrongPass#2026",
                  "phone": "9876543210",
                  "addressLine": "Plot 12, Shastri Nagar",
                  "district": "Pune",
                  "state": "Maharashtra"
                }
                """.formatted(email);

        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("FARMER"))
                .andReturn();

        JsonNode registerNode = objectMapper.readTree(registerResult.getResponse().getContentAsString());
        String farmerAccessToken = registerNode.get("accessToken").asText();
        String farmerRefreshToken = registerNode.get("refreshToken").asText();

        // Password must be BCrypt-hashed in DB
        UserEntity savedUser = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        assertThat(savedUser.getPasswordHash()).startsWith("$2");
        assertThat(savedUser.getPasswordHash()).isNotEqualTo("StrongPass#2026");

        // Farmer cannot access admin endpoint (403 Forbidden)
        mockMvc.perform(get("/api/v1/admin/ping")
                        .header("Authorization", "Bearer " + farmerAccessToken))
                .andExpect(status().isForbidden());

        // Farmer cannot log into admin portal (generic 401)
        mockMvc.perform(post("/api/v1/auth/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"StrongPass#2026"}
                                """.formatted(email)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password."));

        // Wrong password returns identical generic error
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"WrongPassword!"}
                                """.formatted(email)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password."));

        // Profile GET & PUT
        mockMvc.perform(get("/api/v1/me/profile")
                        .header("Authorization", "Bearer " + farmerAccessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Asha Patil"))
                .andExpect(jsonPath("$.phone").value("9876543210"))
                .andExpect(jsonPath("$.addressLine").value("Plot 12, Shastri Nagar"))
                .andExpect(jsonPath("$.district").value("Pune"));

        mockMvc.perform(put("/api/v1/me/profile")
                        .header("Authorization", "Bearer " + farmerAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Asha R. Patil",
                                  "phone": "+91-9876543211",
                                  "addressLine": "Farm Road 4",
                                  "district": "Satara",
                                  "state": "Maharashtra",
                                  "country": "India",
                                  "latitude": 17.6805,
                                  "longitude": 74.0183,
                                  "primaryLanguage": "mr"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Asha R. Patil"))
                .andExpect(jsonPath("$.district").value("Satara"));

        // Refresh rotates token
        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(farmerRefreshToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        String rotatedRefresh = objectMapper
                .readTree(refreshResult.getResponse().getContentAsString())
                .get("refreshToken")
                .asText();

        // Logout revokes refresh token
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + farmerAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(rotatedRefresh)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(rotatedRefresh)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminCanLoginAndAccessAdminEndpoint() throws Exception {
        String adminEmail = "admin." + UUID.randomUUID() + "@example.com";
        UserEntity admin = new UserEntity();
        admin.setEmail(adminEmail);
        admin.setPasswordHash(passwordEncoder.encode("AdminPass#2026"));
        admin.setRole(UserRole.ADMIN);
        admin.setStatus(AccountStatus.ACTIVE);
        admin.setEmailVerified(true);
        userRepository.save(admin);

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"AdminPass#2026"}
                                """.formatted(adminEmail)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andReturn();

        String adminToken = objectMapper
                .readTree(loginResult.getResponse().getContentAsString())
                .get("accessToken")
                .asText();

        mockMvc.perform(get("/api/v1/admin/ping")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OK"))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void forgotAndResetPasswordFlowWorksWithGenericResponse() throws Exception {
        String email = "reset." + UUID.randomUUID() + "@example.com";
        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("OldPass#2026"));
        user.setRole(UserRole.FARMER);
        user.setStatus(AccountStatus.ACTIVE);
        user = userRepository.save(user);

        // Generic response for unknown email (zero reset tokens persisted)
        long tokenCountBefore = passwordResetTokenRepository.count();
        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"unknown.%s@example.com"}
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").exists());
        assertThat(passwordResetTokenRepository.count()).isEqualTo(tokenCountBefore);

        // Registered active email in dev-log mode returns dev-mode console message without exposing raw token
        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s"}
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(
                        "Reset token generated successfully. Check the backend console in development mode."));
        assertThat(passwordResetTokenRepository.count()).isEqualTo(tokenCountBefore + 1);

        // Mobile LAN origin CORS preflight is allowed for forgot-password
        mockMvc.perform(options("/api/v1/auth/forgot-password")
                        .header("Origin", "http://10.114.192.94:5173")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://10.114.192.94:5173"));

        // Expired token must be rejected
        String expiredRawToken = TokenHashUtil.generateOpaqueToken();
        PasswordResetTokenEntity expiredEntity = new PasswordResetTokenEntity();
        expiredEntity.setUser(user);
        expiredEntity.setTokenHash(TokenHashUtil.sha256Hex(expiredRawToken));
        expiredEntity.setExpiresAt(Instant.now().minus(1, ChronoUnit.MINUTES));
        passwordResetTokenRepository.save(expiredEntity);

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token":"%s","newPassword":"NewPass#2026"}
                                """.formatted(expiredRawToken)))
                .andExpect(status().isBadRequest());

        String rawToken = TokenHashUtil.generateOpaqueToken();
        PasswordResetTokenEntity resetToken = new PasswordResetTokenEntity();
        resetToken.setUser(user);
        resetToken.setTokenHash(TokenHashUtil.sha256Hex(rawToken));
        resetToken.setExpiresAt(Instant.now().plus(15, ChronoUnit.MINUTES));
        passwordResetTokenRepository.save(resetToken);

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token":"%s","newPassword":"NewPass#2026"}
                                """.formatted(rawToken)))
                .andExpect(status().isOk());

        // Used token cannot be reused
        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token":"%s","newPassword":"AnotherPass#2026"}
                                """.formatted(rawToken)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"NewPass#2026"}
                                """.formatted(email)))
                .andExpect(status().isOk());
    }

    @Test
    void authRateLimiterBlocksExcessiveRequests() throws Exception {
        AuthRateLimitFilter filter = new AuthRateLimitFilter(2, 60);
        for (int i = 0; i < 2; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/auth/login");
            req.setRemoteAddr("10.0.0.5");
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, new MockFilterChain());
            assertThat(res.getStatus()).isEqualTo(200);
        }

        MockHttpServletRequest blockedReq = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        blockedReq.setRemoteAddr("10.0.0.5");
        MockHttpServletResponse blockedRes = new MockHttpServletResponse();
        filter.doFilter(blockedReq, blockedRes, new MockFilterChain());
        assertThat(blockedRes.getStatus()).isEqualTo(429);
    }

    @Test
    void registrationValidationRejectsInvalidAndDuplicateInputs() throws Exception {
        // 1. Invalid inputs across all required registration fields -> 400 Bad Request with fieldErrors
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Ram123!",
                                  "email": "invalid-email",
                                  "password": "weak",
                                  "confirmPassword": "different",
                                  "phone": "12345abc",
                                  "addressLine": "   "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.confirmPassword").exists())
                .andExpect(jsonPath("$.fieldErrors.phone").exists())
                .andExpect(jsonPath("$.fieldErrors.addressLine").exists());

        // 2. Non-Indian / wrong-digit phone + short name + short address -> 400 Bad Request
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Ab",
                                  "email": "valid.test@example.com",
                                  "password": "StrongPass#2026",
                                  "confirmPassword": "StrongPass#2026",
                                  "phone": "5123456789",
                                  "addressLine": "123"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists())
                .andExpect(jsonPath("$.fieldErrors.phone").exists())
                .andExpect(jsonPath("$.fieldErrors.addressLine").exists());

        // 3. Valid registration saves properly, then duplicate email and duplicate phone return 409 Conflict
        String uniqueEmail = "validated." + UUID.randomUUID() + "@example.com";
        String uniquePhone = "9898" + String.format("%06d", Math.abs(UUID.randomUUID().hashCode()) % 1_000_000);

        mockMvc.perform(get("/api/v1/auth/check-availability")
                        .param("email", uniqueEmail)
                        .param("phone", uniquePhone))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emailRegistered").value(false))
                .andExpect(jsonPath("$.phoneRegistered").value(false));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "  Ramesh Kulkarni  ",
                                  "email": "  %s  ",
                                  "password": "StrongPass#2026",
                                  "confirmPassword": "StrongPass#2026",
                                  "phone": "%s",
                                  "addressLine": "  Plot 22, Krishi Nagar  ",
                                  "district": "Pune",
                                  "state": "Maharashtra"
                                }
                                """.formatted(uniqueEmail, uniquePhone)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.fullName").value("Ramesh Kulkarni"));

        // Availability reflects registered email & phone
        mockMvc.perform(get("/api/v1/auth/check-availability")
                        .param("email", uniqueEmail.toUpperCase())
                        .param("phone", uniquePhone))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emailRegistered").value(true))
                .andExpect(jsonPath("$.phoneRegistered").value(true));

        // Duplicate email -> 409 Conflict with fieldErrors.email
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Another Farmer",
                                  "email": "%s",
                                  "password": "StrongPass#2026",
                                  "confirmPassword": "StrongPass#2026",
                                  "phone": "9876001122",
                                  "addressLine": "Plot 99, Green Park"
                                }
                                """.formatted(uniqueEmail)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.fieldErrors.email").exists());

        // Duplicate phone -> 409 Conflict with fieldErrors.phone
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Another Farmer",
                                  "email": "other.%s@example.com",
                                  "password": "StrongPass#2026",
                                  "confirmPassword": "StrongPass#2026",
                                  "phone": "%s",
                                  "addressLine": "Plot 99, Green Park"
                                }
                                """.formatted(UUID.randomUUID(), uniquePhone)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.fieldErrors.phone").exists());

        // Existing login continues working for newly registered user
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"StrongPass#2026"}
                                """.formatted(uniqueEmail)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test
    void smtpMailServiceSendsResetEmailAndRejectsMissingCredentials() {
        JavaMailSender mockSender = mock(JavaMailSender.class);

        SmtpMailService missingCredsService = new SmtpMailService(
                mockSender, "", "", "", "https://agrismart.example.com");
        assertThatThrownBy(() -> missingCredsService.sendPasswordResetInstructions("farmer@example.com", "tok123"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("MAIL_USERNAME");

        SmtpMailService validService = new SmtpMailService(
                mockSender, "sender@gmail.com", "app-pass", "sender@gmail.com", "https://agrismart.example.com");
        validService.sendPasswordResetInstructions("farmer@example.com", "tok123");

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mockSender).send(captor.capture());
        SimpleMailMessage sent = captor.getValue();
        assertThat(sent.getTo()).containsExactly("farmer@example.com");
        assertThat(sent.getText()).contains("https://agrismart.example.com/reset-password?token=tok123");
        assertThat(sent.getText()).contains("15 minutes");
    }

    @Test
    void adminBootstrapSupportsAliasEnvVarsAndAdminPortalLoginWorksWithBcrypt() throws Exception {
        String aliasEmail = "  Alias.Admin." + UUID.randomUUID() + "@Example.COM ";
        String rawPass = "AdminAliasPass#2026";

        AdminBootstrapRunner runner = new AdminBootstrapRunner(
                userRepository, passwordEncoder, "", "", aliasEmail, rawPass);
        runner.run();
        // Second invocation is idempotent and does not duplicate or overwrite
        runner.run();

        String normalized = aliasEmail.trim().toLowerCase();
        UserEntity admin = userRepository.findByEmailIgnoreCase(normalized).orElseThrow();
        assertThat(admin.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(admin.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(admin.isEmailVerified()).isTrue();
        assertThat(passwordEncoder.matches(rawPass, admin.getPasswordHash())).isTrue();

        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(normalized.toUpperCase(), rawPass)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        String adminToken = objectMapper.readTree(loginRes.getResponse().getContentAsString())
                .get("accessToken").asText();

        mockMvc.perform(get("/api/v1/admin/overview")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFarmers").isNumber());
    }
}
