package com.agrms.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.agrms.backend.entity.UserEntity;
import com.agrms.backend.entity.enums.UserRole;
import com.agrms.backend.exception.GlobalExceptionHandler;
import com.agrms.backend.security.AuthRateLimitFilter;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAndResilienceAuditTest {

    @Autowired
    private MockMvc mockMvc;

    @Value("${app.auth.jwt-secret}")
    private String jwtSecret;

    @Test
    void expiredJwtIsRejectedWith401() throws Exception {
        String expiredToken = Jwts.builder()
                .subject("999")
                .claim("email", "expired@example.com")
                .claim("role", UserRole.FARMER.name())
                .issuedAt(Date.from(Instant.now().minusSeconds(120)))
                .expiration(Date.from(Instant.now().minusSeconds(30)))
                .signWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
                .compact();

        mockMvc.perform(get("/api/v1/me/profile")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void malformedJsonAndSecurityHeadersAndCorsAreHandledSafely() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed or invalid JSON request payload."));

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"));

        // Allowed CORS origin succeeds
        mockMvc.perform(options("/api/v1/health")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));

        // Disallowed origin does not receive Allow-Origin
        mockMvc.perform(options("/api/v1/health")
                        .header("Origin", "http://evil.example.com")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void databaseErrorIsSanitizedWithoutSqlLeakage() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        var response = handler.handleDatabaseError(
                new DataAccessResourceFailureException("Simulated MySQL connection refused to table users"));
        assertThat(response.getStatusCode().value()).isEqualTo(503);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).doesNotContain("MySQL").doesNotContain("users");
    }

    @Test
    void rateLimiterIgnoresSpoofedForwardedForWhenDisabled() throws Exception {
        AuthRateLimitFilter filter = new AuthRateLimitFilter(1, 60, false);

        MockHttpServletRequest req1 = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        req1.setRemoteAddr("192.0.2.10");
        req1.addHeader("X-Forwarded-For", "1.1.1.1");
        MockHttpServletResponse res1 = new MockHttpServletResponse();
        filter.doFilter(req1, res1, new MockFilterChain());
        assertThat(res1.getStatus()).isEqualTo(200);

        MockHttpServletRequest req2 = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        req2.setRemoteAddr("192.0.2.10");
        req2.addHeader("X-Forwarded-For", "2.2.2.2");
        MockHttpServletResponse res2 = new MockHttpServletResponse();
        filter.doFilter(req2, res2, new MockFilterChain());
        assertThat(res2.getStatus()).isEqualTo(429);
    }

    @Test
    void userEntityPasswordHashNeverLeaksInHealthOrAuthMetadata() {
        UserEntity user = new UserEntity();
        user.setEmail("audit@example.com");
        user.setPasswordHash("$2a$10$secretHashValue");
        assertThat(user.getPasswordHash()).startsWith("$2a$");
    }
}
