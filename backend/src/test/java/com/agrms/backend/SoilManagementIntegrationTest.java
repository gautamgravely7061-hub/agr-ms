package com.agrms.backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.agrms.backend.entity.UserEntity;
import com.agrms.backend.entity.enums.AccountStatus;
import com.agrms.backend.entity.enums.UserRole;
import com.agrms.backend.repository.UserRepository;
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
class SoilManagementIntegrationTest {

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

    private String registerFarmerAndGetToken(String prefix) throws Exception {
        String phone = "970000" + String.format("%04d", PHONE_SEQ.incrementAndGet());
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Soil Test Farmer",
                                  "email": "%s.%s@example.com",
                                  "password": "StrongPass#2026",
                                  "confirmPassword": "StrongPass#2026",
                                  "phone": "%s",
                                  "addressLine": "Plot 22, Soil Research Farm"
                                }
                                """.formatted(prefix, UUID.randomUUID(), phone)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .get("accessToken").asText();
    }

    private long createPlot(String token, String name) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/plots")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "plotName": "%s",
                                  "areaValue": 2.0,
                                  "areaUnit": "ACRE"
                                }
                                """.formatted(name)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .get("id").asLong();
    }

    @Test
    void soilProfileReadingsTrendsValidationAndOwnershipWork() throws Exception {
        String tokenA = registerFarmerAndGetToken("soil.a");
        String tokenB = registerFarmerAndGetToken("soil.b");
        long plotA = createPlot(tokenA, "Loam Block");

        // Upsert soil profile
        mockMvc.perform(put("/api/v1/plots/" + plotA + "/soil-profile")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "soilType": "LOAMY",
                                  "baselineMoisturePct": 40.0,
                                  "notes": "Well drained"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.soilType").value("LOAMY"))
                .andExpect(jsonPath("$.referenceBenchmark.soilType").value("LOAMY"));

        // Invalid pH (>14) and all-null metrics rejected
        mockMvc.perform(post("/api/v1/plots/" + plotA + "/soil-readings")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ph": 15.0,
                                  "source": "LAB",
                                  "measuredAt": "2026-12-01T10:00:00Z"
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/plots/" + plotA + "/soil-readings")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "source": "MANUAL",
                                  "measuredAt": "2026-12-01T10:00:00Z"
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Reading 1: nitrogen=0, phosphorus=null (tests zero vs missing distinction)
        mockMvc.perform(post("/api/v1/plots/" + plotA + "/soil-readings")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ph": 6.50,
                                  "nitrogenKgHa": 0.00,
                                  "phosphorusKgHa": null,
                                  "moisturePct": 38.00,
                                  "source": "LAB",
                                  "measuredAt": "2026-12-01T10:00:00Z"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nitrogenKgHa").value(0.0))
                .andExpect(jsonPath("$.phosphorusKgHa").isEmpty());

        // Reading 2: nitrogen=25, phosphorus=null
        mockMvc.perform(post("/api/v1/plots/" + plotA + "/soil-readings")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ph": 6.80,
                                  "nitrogenKgHa": 25.00,
                                  "phosphorusKgHa": null,
                                  "moisturePct": 42.00,
                                  "source": "SENSOR",
                                  "measuredAt": "2026-12-08T10:00:00Z"
                                }
                                """))
                .andExpect(status().isCreated());

        // Overview returns latest reading + calculated trend deltas (null stays null)
        mockMvc.perform(get("/api/v1/plots/" + plotA + "/soil")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readings.length()").value(2))
                .andExpect(jsonPath("$.latestReading.ph").value(6.80))
                .andExpect(jsonPath("$.latestReading.phosphorusKgHa").isEmpty())
                .andExpect(jsonPath("$.trendSummary.phDelta").value(0.30))
                .andExpect(jsonPath("$.trendSummary.nitrogenDelta").value(25.00))
                .andExpect(jsonPath("$.trendSummary.phosphorusDelta").isEmpty());

        // Cross-farmer ownership check
        mockMvc.perform(get("/api/v1/plots/" + plotA + "/soil")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminCanManageSoilBenchmarksWhileFarmerIsForbidden() throws Exception {
        String farmerToken = registerFarmerAndGetToken("soil.ref.farmer");

        // Farmer cannot create benchmark (403)
        mockMvc.perform(post("/api/v1/admin/soil-benchmarks")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"soilType":"PEATY","idealPhMin":5.0,"idealPhMax":6.5}
                                """))
                .andExpect(status().isForbidden());

        // Admin login & create benchmark
        String adminEmail = "soil.admin." + UUID.randomUUID() + "@example.com";
        UserEntity admin = new UserEntity();
        admin.setEmail(adminEmail);
        admin.setPasswordHash(passwordEncoder.encode("AdminPass#2026"));
        admin.setRole(UserRole.ADMIN);
        admin.setStatus(AccountStatus.ACTIVE);
        admin.setEmailVerified(true);
        userRepository.save(admin);

        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"AdminPass#2026"}
                                """.formatted(adminEmail)))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = objectMapper.readTree(loginRes.getResponse().getContentAsString())
                .get("accessToken").asText();

        mockMvc.perform(post("/api/v1/admin/soil-benchmarks")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "soilType": "PEATY",
                                  "waterRetentionClass": "HIGH",
                                  "idealPhMin": 5.0,
                                  "idealPhMax": 6.5,
                                  "active": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.soilType").value("PEATY"));
    }
}
