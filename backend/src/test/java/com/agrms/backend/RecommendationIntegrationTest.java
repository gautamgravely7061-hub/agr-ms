package com.agrms.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.agrms.backend.exception.MlServiceUnavailableException;
import com.agrms.backend.ml.HttpMlServiceClient;
import com.agrms.backend.ml.MlServiceClient;
import com.agrms.backend.ml.MlServiceClient.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RecommendationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private MlServiceClient mlServiceClient;

    private static final java.util.concurrent.atomic.AtomicInteger PHONE_SEQ =
            new java.util.concurrent.atomic.AtomicInteger(100);

    private String registerFarmer(String prefix) throws Exception {
        String phone = "950000" + String.format("%04d", PHONE_SEQ.incrementAndGet());
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "AI Farmer",
                                  "email": "%s.%s@example.com",
                                  "password": "StrongPass#2026",
                                  "confirmPassword": "StrongPass#2026",
                                  "phone": "%s",
                                  "addressLine": "Plot 18, Advisory Road"
                                }
                                """.formatted(prefix, UUID.randomUUID(), phone)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .get("accessToken").asText();
    }

    private long createPlotWithSoil(String token) throws Exception {
        MvcResult plotRes = mockMvc.perform(post("/api/v1/plots")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"plotName":"AI Plot","areaValue":3.0,"areaUnit":"ACRE"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long plotId = objectMapper.readTree(plotRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/v1/plots/" + plotId + "/soil-profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"soilType":"LOAMY","baselineMoisturePct":36.0}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/plots/" + plotId + "/soil-readings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ph": 6.6,
                                  "nitrogenKgHa": 85.0,
                                  "phosphorusKgHa": 40.0,
                                  "potassiumKgHa": 180.0,
                                  "moisturePct": 24.0,
                                  "source": "LAB",
                                  "measuredAt": "2026-12-09T08:00:00Z"
                                }
                                """))
                .andExpect(status().isCreated());

        return plotId;
    }

    private long createCrop(String token, long plotId) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/crops")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "plotId": %d,
                                  "cropName": "Wheat",
                                  "plantedAreaValue": 2.0,
                                  "plantedAreaUnit": "ACRE",
                                  "plantingDate": "2026-11-15",
                                  "status": "ACTIVE",
                                  "growthStage": "VEGETATIVE"
                                }
                                """.formatted(plotId)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void recommendationSuccessHistoryInvalidInputAndOutageFallbackWork() throws Exception {
        String tokenA = registerFarmer("rec.a");
        String tokenB = registerFarmer("rec.b");
        long plotA = createPlotWithSoil(tokenA);
        long cropA = createCrop(tokenA, plotA);

        when(mlServiceClient.predictCrop(any())).thenReturn(new MlCropResponse(
                List.of(new MlCropSuggestion("wheat", 1, 0.87, "model_probability", List.of("Matches pH 6.6"))),
                "rf-crop-baseline-v1",
                false,
                "Public crop dataset",
                Map.of("ph", 6.6),
                List.of("Assumes standard NPK scales"),
                List.of(),
                "Advisory only"));

        when(mlServiceClient.recommendFertilizer(any())).thenReturn(new MlFertilizerResponse(
                "Wheat",
                true,
                "rules-fertilizer-v1",
                Map.of("nitrogen", "kg/ha"),
                Map.of("nitrogen", 85.0),
                Map.of("nitrogen", "LOW"),
                List.of("Apply split nitrogen."),
                "pH favorable",
                List.of("Deterministic rules"),
                List.of(),
                "Nitrogen is below target band.",
                "Not certified advice"));

        when(mlServiceClient.recommendIrrigation(any())).thenReturn(new MlIrrigationResponse(
                "Wheat",
                "IRRIGATE",
                "MODERATE",
                true,
                "rules-irrigation-v1",
                "Irrigate in morning hours.",
                Map.of("soil_moisture", 24.0),
                List.of("Moisture below 30%"),
                List.of("Deterministic rules"),
                List.of(),
                "Irrigation recommended.",
                "Not certified advice"));

        // 1. Invalid or missing mandatory inputs (pH > 14, empty payload, missing NPK/weather, unowned plot) rejected before ML call
        mockMvc.perform(post("/api/v1/recommendations/crop")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ph": 16.0}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/recommendations/crop")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.nitrogen").exists())
                .andExpect(jsonPath("$.fieldErrors.phosphorus").exists())
                .andExpect(jsonPath("$.fieldErrors.potassium").exists())
                .andExpect(jsonPath("$.fieldErrors.ph").exists())
                .andExpect(jsonPath("$.fieldErrors.temperature").exists())
                .andExpect(jsonPath("$.fieldErrors.humidity").exists())
                .andExpect(jsonPath("$.fieldErrors.rainfall").exists());

        // Partial plot soil without weather inputs must NOT silently impute medians
        mockMvc.perform(post("/api/v1/recommendations/crop")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"plotId": %d, "season": "RABI"}
                                """.formatted(plotA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.temperature").exists())
                .andExpect(jsonPath("$.fieldErrors.humidity").exists())
                .andExpect(jsonPath("$.fieldErrors.rainfall").exists());

        mockMvc.perform(post("/api/v1/recommendations/crop")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"plotId": %d, "ph": 6.5}
                                """.formatted(plotA)))
                .andExpect(status().isNotFound());

        verify(mlServiceClient, never()).predictCrop(any());

        // 2. Success scenarios persist history with plot/crop links (plot supplies NPK+pH, request supplies weather)
        mockMvc.perform(post("/api/v1/recommendations/crop")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "plotId": %d,
                                  "season": "RABI",
                                  "temperature": 21.0,
                                  "humidity": 52.0,
                                  "rainfall": 75.0
                                }
                                """.formatted(plotA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.recType").value("CROP"))
                .andExpect(jsonPath("$.modelVersion").value("rf-crop-baseline-v1"))
                .andExpect(jsonPath("$.fallback").value(false))
                .andExpect(jsonPath("$.mlServiceUnavailable").value(false));

        mockMvc.perform(post("/api/v1/recommendations/fertilizer")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cropId": %d}
                                """.formatted(cropA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.recType").value("FERTILIZER"))
                .andExpect(jsonPath("$.cropName").value("Wheat"))
                .andExpect(jsonPath("$.modelVersion").value("rules-fertilizer-v1"));

        mockMvc.perform(post("/api/v1/recommendations/irrigation")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cropId": %d, "forecastRainMm": 0.0}
                                """.formatted(cropA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.recType").value("IRRIGATION"))
                .andExpect(jsonPath("$.modelVersion").value("rules-irrigation-v1"));

        // 3. Timeout / ML-service-down degrades gracefully without crashing dashboard
        when(mlServiceClient.predictCrop(any()))
                .thenThrow(new MlServiceUnavailableException("Read timed out"));

        MvcResult fallbackRes = mockMvc.perform(post("/api/v1/recommendations/crop")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "plotId": %d,
                                  "temperature": 21.0,
                                  "humidity": 52.0,
                                  "rainfall": 75.0
                                }
                                """.formatted(plotA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mlServiceUnavailable").value(true))
                .andExpect(jsonPath("$.fallback").value(true))
                .andExpect(jsonPath("$.modelVersion").value("backend-degraded-fallback-v1"))
                .andReturn();
        String fallbackOutJson = objectMapper.readTree(fallbackRes.getResponse().getContentAsString())
                .get("outputJson").asText();
        var fallbackTree = objectMapper.readTree(fallbackOutJson);
        assertThat(fallbackTree.get("recommendations").size()).isGreaterThan(0);
        assertThat(fallbackTree.get("recommendations").get(0).get("score").isNull()).isTrue();
        assertThat(fallbackTree.get("recommendations").get(0).get("score_type").asText()).isEqualTo("rules_rank_only");

        // History shows all 4 persisted entries for Farmer A, 0 for Farmer B
        mockMvc.perform(get("/api/v1/recommendations/history")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")))
                .andExpect(jsonPath("$.totalElements").value(4));

        mockMvc.perform(get("/api/v1/recommendations/history")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        // Farmer dashboard still succeeds cleanly
        mockMvc.perform(get("/api/v1/farmer/dashboard")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recentRecommendation.modelVersion").value("backend-degraded-fallback-v1"));
    }

    @Test
    void httpMlServiceClientCircuitBreakerOpensAfterThresholdFailures() {
        HttpMlServiceClient client = new HttpMlServiceClient("http://127.0.0.1:19999", 100, 100, 2, 30);
        MlCropRequest req = new MlCropRequest(80.0, 40.0, 40.0, 6.5, null, 25.0, 70.0, 100.0, "LOAMY", "RABI", null, 3);

        assertThatThrownBy(() -> client.predictCrop(req))
                .isInstanceOf(MlServiceUnavailableException.class);
        assertThat(client.isCircuitOpen()).isFalse();

        assertThatThrownBy(() -> client.predictCrop(req))
                .isInstanceOf(MlServiceUnavailableException.class);
        assertThat(client.isCircuitOpen()).isTrue();

        assertThatThrownBy(() -> client.predictCrop(req))
                .isInstanceOf(MlServiceUnavailableException.class)
                .hasMessageContaining("circuit breaker is open");
    }
}
