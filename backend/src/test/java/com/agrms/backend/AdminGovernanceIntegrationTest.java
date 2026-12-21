package com.agrms.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.agrms.backend.entity.UserEntity;
import com.agrms.backend.entity.enums.AccountStatus;
import com.agrms.backend.entity.enums.UserRole;
import com.agrms.backend.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminGovernanceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private static final java.util.concurrent.atomic.AtomicInteger PHONE_SEQ =
            new java.util.concurrent.atomic.AtomicInteger(100);

    private record SessionTokens(long userId, String accessToken, String refreshToken) {}

    private SessionTokens registerFarmer(String prefix) throws Exception {
        String email = prefix + "." + UUID.randomUUID() + "@example.com";
        String phone = "910000" + String.format("%04d", PHONE_SEQ.incrementAndGet());
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Governed Farmer",
                                  "email": "%s",
                                  "password": "StrongPass#2026",
                                  "confirmPassword": "StrongPass#2026",
                                  "phone": "%s",
                                  "addressLine": "Plot 10, Governance Road",
                                  "district": "Nagpur",
                                  "state": "Maharashtra"
                                }
                                """.formatted(email, phone)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode node = objectMapper.readTree(res.getResponse().getContentAsString());
        return new SessionTokens(
                node.get("user").get("id").asLong(),
                node.get("accessToken").asText(),
                node.get("refreshToken").asText());
    }

    private String createAdminAndLogin() throws Exception {
        String email = "gov.admin." + UUID.randomUUID() + "@example.com";
        UserEntity admin = new UserEntity();
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode("AdminPass#2026"));
        admin.setRole(UserRole.ADMIN);
        admin.setStatus(AccountStatus.ACTIVE);
        admin.setEmailVerified(true);
        userRepository.save(admin);

        MvcResult res = mockMvc.perform(post("/api/v1/auth/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"AdminPass#2026"}
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .get("accessToken").asText();
    }

    @Test
    void farmerIsForbiddenFromAllAdminEndpoints() throws Exception {
        SessionTokens farmer = registerFarmer("rbac.farmer");
        String token = farmer.accessToken();

        mockMvc.perform(get("/api/v1/admin/overview").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/farmers").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/v1/admin/farmers/" + farmer.userId() + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"SUSPENDED"}
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/admin/farmers/" + farmer.userId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/master-crops").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/admin/master-crops")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cropName":"Barley"}
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/diseases-pests").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/recommendations").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/audit-logs").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminGovernanceCatalogsAndAuditWorkWithoutExposingSecrets() throws Exception {
        SessionTokens farmer = registerFarmer("gov.target");
        String adminToken = createAdminAndLogin();

        // Overview
        mockMvc.perform(get("/api/v1/admin/overview")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFarmers").isNumber());

        // List farmers & confirm passwordHash is never exposed
        MvcResult farmersRes = mockMvc.perform(get("/api/v1/admin/farmers?search=Governed&page=0&size=10")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andReturn();
        String farmersJson = farmersRes.getResponse().getContentAsString();
        assertThat(farmersJson).doesNotContain("passwordHash");
        assertThat(farmersJson).doesNotContain("$2a$");

        // Suspend farmer -> revokes active refresh token
        mockMvc.perform(patch("/api/v1/admin/farmers/" + farmer.userId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"SUSPENDED","emailVerified":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"))
                .andExpect(jsonPath("$.emailVerified").value(true));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(farmer.refreshToken())))
                .andExpect(status().isUnauthorized());

        // Reactivate & update farmer
        mockMvc.perform(put("/api/v1/admin/farmers/" + farmer.userId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Governed Farmer Updated",
                                  "phone": "+91-9999999999",
                                  "district": "Wardha",
                                  "state": "Maharashtra",
                                  "country": "India",
                                  "status": "ACTIVE",
                                  "emailVerified": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.district").value("Wardha"));

        // Master Crop CRUD
        MvcResult cropRes = mockMvc.perform(post("/api/v1/admin/master-crops")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cropName": "Soybean",
                                  "category": "OILSEED",
                                  "typicalSeason": "KHARIF",
                                  "typicalDurationDays": 105,
                                  "cultivationGuidelines": "Avoid waterlogging during pod filling."
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cropName").value("Soybean"))
                .andReturn();
        long masterCropId = objectMapper.readTree(cropRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/v1/admin/master-crops/" + masterCropId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cropName": "Soybean",
                                  "category": "PULSE_OILSEED",
                                  "typicalSeason": "KHARIF",
                                  "typicalDurationDays": 110,
                                  "active": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.typicalDurationDays").value(110));

        // Disease/Pest KB CRUD
        mockMvc.perform(post("/api/v1/admin/diseases-pests")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entryType": "DISEASE",
                                  "name": "Soybean Rust",
                                  "affectedCrops": "Soybean",
                                  "symptoms": "Reddish-brown pustules on lower leaves.",
                                  "preventiveMeasures": "Use resistant cultivars and monitor humid periods."
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Soybean Rust"));

        // AI Recommendation Audit & Governance Audit Logs
        mockMvc.perform(get("/api/v1/admin/recommendations?page=0&size=10")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray());

        mockMvc.perform(get("/api/v1/admin/audit-logs?page=0&size=20")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").isNumber());

        // Safe farmer deletion
        mockMvc.perform(delete("/api/v1/admin/farmers/" + farmer.userId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        assertThat(userRepository.findById(farmer.userId())).isEmpty();
    }
}
