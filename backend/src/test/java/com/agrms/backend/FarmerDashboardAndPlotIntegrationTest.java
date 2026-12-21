package com.agrms.backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.agrms.backend.entity.*;
import com.agrms.backend.entity.enums.*;
import com.agrms.backend.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class FarmerDashboardAndPlotIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private FarmerProfileRepository farmerProfileRepository;

    @Autowired
    private FarmPlotRepository farmPlotRepository;

    @Autowired
    private CropRepository cropRepository;

    @Autowired
    private WeatherSnapshotRepository weatherSnapshotRepository;

    @Autowired
    private RecommendationRepository recommendationRepository;

    @Autowired
    private EntityManager entityManager;

    private static final java.util.concurrent.atomic.AtomicInteger PHONE_SEQ =
            new java.util.concurrent.atomic.AtomicInteger(100);

    private String registerAndGetToken(String email) throws Exception {
        String phone = "930000" + String.format("%04d", PHONE_SEQ.incrementAndGet());
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Test Farmer",
                                  "email": "%s",
                                  "password": "StrongPass#2026",
                                  "confirmPassword": "StrongPass#2026",
                                  "phone": "%s",
                                  "addressLine": "Plot 14, Dashboard Road"
                                }
                                """.formatted(email, phone)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("accessToken").asText();
    }

    @Test
    void emptyDashboardReturnsZeroDatabaseCountsAndNullSummaries() throws Exception {
        String token = registerAndGetToken("dash.empty." + UUID.randomUUID() + "@example.com");

        mockMvc.perform(get("/api/v1/farmer/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPlots").value(0))
                .andExpect(jsonPath("$.totalCrops").value(0))
                .andExpect(jsonPath("$.activeCrops").value(0))
                .andExpect(jsonPath("$.weatherSummary").isEmpty())
                .andExpect(jsonPath("$.latestSoilStatus").isEmpty())
                .andExpect(jsonPath("$.recentRecommendation").isEmpty())
                .andExpect(jsonPath("$.recentCrops").isEmpty());
    }

    @Test
    void plotCrudOwnershipAndCalculatedDashboardMetricsWork() throws Exception {
        String emailA = "farmer.a." + UUID.randomUUID() + "@example.com";
        String emailB = "farmer.b." + UUID.randomUUID() + "@example.com";
        String tokenA = registerAndGetToken(emailA);
        String tokenB = registerAndGetToken(emailB);

        // Create plot for Farmer A
        MvcResult createPlotRes = mockMvc.perform(post("/api/v1/plots")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "plotName": "South Ridge",
                                  "areaValue": 3.25,
                                  "areaUnit": "ACRE",
                                  "irrigationSource": "Drip"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.plotName").value("South Ridge"))
                .andReturn();

        long plotId = objectMapper.readTree(createPlotRes.getResponse().getContentAsString())
                .get("id").asLong();

        // Farmer B cannot update or delete Farmer A's plot
        mockMvc.perform(put("/api/v1/plots/" + plotId)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"plotName":"Hijack","areaValue":1.0,"areaUnit":"ACRE"}
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/plots/" + plotId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Populate real DB crop, soil reading, weather, and recommendation for Farmer A
        FarmPlotEntity plot = farmPlotRepository.findById(plotId).orElseThrow();
        FarmerProfileEntity farmer = farmerProfileRepository.findById(plot.getFarmer().getId()).orElseThrow();

        CropEntity crop = new CropEntity();
        crop.setFarmer(farmer);
        crop.setPlot(plot);
        crop.setCropName("Wheat");
        crop.setVariety("HD-2967");
        crop.setPlantedAreaValue(new BigDecimal("2.00"));
        crop.setPlantedAreaUnit(AreaUnit.ACRE);
        crop.setPlantingDate(LocalDate.of(2026, 11, 20));
        crop.setStatus(CropStatus.ACTIVE);
        cropRepository.save(crop);

        SoilProfileEntity soilProfile = new SoilProfileEntity();
        soilProfile.setPlot(plot);
        soilProfile.setSoilType("LOAMY");
        entityManager.persist(soilProfile);

        SoilReadingEntity reading = new SoilReadingEntity();
        reading.setSoilProfile(soilProfile);
        reading.setPh(new BigDecimal("6.80"));
        reading.setNitrogenKgHa(new BigDecimal("140.00"));
        reading.setMoisturePct(new BigDecimal("41.50"));
        reading.setSource(SoilReadingSource.LAB);
        reading.setMeasuredAt(Instant.now());
        entityManager.persist(reading);

        WeatherSnapshotEntity ws = new WeatherSnapshotEntity();
        ws.setFarmer(farmer);
        ws.setLatitude(new BigDecimal("18.520400"));
        ws.setLongitude(new BigDecimal("73.856700"));
        ws.setProviderName("OPEN_METEO");
        ws.setSnapshotType(SnapshotType.CURRENT);
        ws.setTempCurrentC(new BigDecimal("26.50"));
        ws.setHumidityPct(new BigDecimal("58.00"));
        ws.setConditionSummary("Partly cloudy");
        ws.setFetchedAt(Instant.now());
        ws.setExpiresAt(Instant.now().plusSeconds(1200));
        weatherSnapshotRepository.save(ws);

        RecommendationEntity rec = new RecommendationEntity();
        rec.setFarmer(farmer);
        rec.setPlot(plot);
        rec.setCrop(crop);
        rec.setRecType(RecommendationType.FERTILIZER);
        rec.setInputSnapshotJson("{}");
        rec.setOutputJson("{}");
        rec.setSummaryText("Apply split nitrogen top-dressing.");
        rec.setModelVersion("rules-v1");
        rec.setFallback(true);
        recommendationRepository.save(rec);

        entityManager.flush();

        // Dashboard calculates real metrics from DB
        mockMvc.perform(get("/api/v1/farmer/dashboard")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPlots").value(1))
                .andExpect(jsonPath("$.totalCrops").value(1))
                .andExpect(jsonPath("$.activeCrops").value(1))
                .andExpect(jsonPath("$.weatherSummary.providerName").value("OPEN_METEO"))
                .andExpect(jsonPath("$.weatherSummary.isDemo").value(false))
                .andExpect(jsonPath("$.latestSoilStatus.soilType").value("LOAMY"))
                .andExpect(jsonPath("$.latestSoilStatus.ph").value(6.80))
                .andExpect(jsonPath("$.recentRecommendation.summaryText").value("Apply split nitrogen top-dressing."))
                .andExpect(jsonPath("$.recentCrops[0].cropName").value("Wheat"));

        // Deleting a plot with active crops returns 409 Conflict
        mockMvc.perform(delete("/api/v1/plots/" + plotId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isConflict());
    }
}
