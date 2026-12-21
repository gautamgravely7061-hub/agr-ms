package com.agrms.backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
class CropLifecycleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static final java.util.concurrent.atomic.AtomicInteger PHONE_SEQ =
            new java.util.concurrent.atomic.AtomicInteger(100);

    private String registerFarmerAndGetToken(String prefix) throws Exception {
        String phone = "920000" + String.format("%04d", PHONE_SEQ.incrementAndGet());
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Crop Test Farmer",
                                  "email": "%s.%s@example.com",
                                  "password": "StrongPass#2026",
                                  "confirmPassword": "StrongPass#2026",
                                  "phone": "%s",
                                  "addressLine": "Plot 12, Crop Test Village"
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
                                  "areaValue": 4.0,
                                  "areaUnit": "ACRE"
                                }
                                """.formatted(name)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .get("id").asLong();
    }

    @Test
    void cropCrudSearchFilterTimelineAndOwnershipIsolationWork() throws Exception {
        String tokenA = registerFarmerAndGetToken("crop.a");
        String tokenB = registerFarmerAndGetToken("crop.b");

        long plotA = createPlot(tokenA, "East Plot");
        long plotA2 = createPlot(tokenA, "West Plot");

        // Date validation rejects expectedHarvestDate < plantingDate
        mockMvc.perform(post("/api/v1/crops")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "plotId": %d,
                                  "cropName": "Wheat",
                                  "plantedAreaValue": 2.0,
                                  "plantedAreaUnit": "ACRE",
                                  "plantingDate": "2026-11-15",
                                  "expectedHarvestDate": "2026-10-01",
                                  "status": "ACTIVE"
                                }
                                """.formatted(plotA)))
                .andExpect(status().isBadRequest());

        // Farmer B cannot create crop on Farmer A's plot
        mockMvc.perform(post("/api/v1/crops")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "plotId": %d,
                                  "cropName": "Rice",
                                  "plantedAreaValue": 1.0,
                                  "plantedAreaUnit": "ACRE",
                                  "plantingDate": "2026-11-01",
                                  "status": "ACTIVE"
                                }
                                """.formatted(plotA)))
                .andExpect(status().isNotFound());

        // Create two crops for Farmer A
        MvcResult crop1Res = mockMvc.perform(post("/api/v1/crops")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "plotId": %d,
                                  "cropName": "Wheat",
                                  "variety": "HD-2967",
                                  "plantedAreaValue": 2.5,
                                  "plantedAreaUnit": "ACRE",
                                  "plantingDate": "2026-11-01",
                                  "expectedHarvestDate": "2027-03-01",
                                  "status": "ACTIVE",
                                  "growthStage": "TILLERING"
                                }
                                """.formatted(plotA)))
                .andExpect(status().isCreated())
                .andReturn();
        long crop1Id = objectMapper.readTree(crop1Res.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/crops")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "plotId": %d,
                                  "cropName": "Maize",
                                  "variety": "Hybrid-1",
                                  "plantedAreaValue": 1.5,
                                  "plantedAreaUnit": "ACRE",
                                  "plantingDate": "2026-09-01",
                                  "actualHarvestDate": "2026-12-01",
                                  "status": "HARVESTED"
                                }
                                """.formatted(plotA2)))
                .andExpect(status().isCreated());

        // Search & filter pagination
        mockMvc.perform(get("/api/v1/crops?search=hd-2967&status=ACTIVE&plotId=" + plotA + "&page=0&size=5")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].cropName").value("Wheat"));

        // Add fertilizer log & irrigation schedule
        mockMvc.perform(post("/api/v1/crops/" + crop1Id + "/fertilizers")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fertilizerName": "Urea",
                                  "npkRatio": "46-0-0",
                                  "quantityValue": 45.0,
                                  "quantityUnit": "KG",
                                  "applicationMethod": "Top dressing",
                                  "appliedAt": "2026-11-20"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fertilizerName").value("Urea"));

        MvcResult irrigRes = mockMvc.perform(post("/api/v1/crops/" + crop1Id + "/irrigations")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "scheduledDate": "2026-11-22",
                                  "scheduledTime": "06:30:00",
                                  "waterAmountLiters": 1200,
                                  "irrigationMethod": "Drip"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andReturn();
        long irrigId = objectMapper.readTree(irrigRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/v1/crops/" + crop1Id + "/irrigations/" + irrigId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"COMPLETED"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.completedAt").isNotEmpty());

        // Detail & timeline includes planting, fertilizer, irrigation, and expected harvest
        mockMvc.perform(get("/api/v1/crops/" + crop1Id)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fertilizerLogs.length()").value(1))
                .andExpect(jsonPath("$.irrigationSchedules.length()").value(1))
                .andExpect(jsonPath("$.timeline.length()").value(4));

        // Cross-crop irrigation overview lists Farmer A's schedule with crop/plot context and isolates Farmer B
        mockMvc.perform(get("/api/v1/crops/irrigations")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].cropName").value("Wheat"))
                .andExpect(jsonPath("$[0].plotName").value("East Plot"))
                .andExpect(jsonPath("$[0].status").value("COMPLETED"));

        mockMvc.perform(get("/api/v1/crops/irrigations")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Farmer B cannot access or delete Farmer A's crop
        mockMvc.perform(get("/api/v1/crops/" + crop1Id)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/crops/" + crop1Id)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Farmer A deletes own crop
        mockMvc.perform(delete("/api/v1/crops/" + crop1Id)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNoContent());
    }
}
