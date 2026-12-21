package com.agrms.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.agrms.backend.service.FarmingReminderScheduler;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.ZoneOffset;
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
class ReportsAndNotificationsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private FarmingReminderScheduler reminderScheduler;

    private static final java.util.concurrent.atomic.AtomicInteger PHONE_SEQ =
            new java.util.concurrent.atomic.AtomicInteger(100);

    private String registerFarmer(String prefix) throws Exception {
        String phone = "960000" + String.format("%04d", PHONE_SEQ.incrementAndGet());
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Report Farmer",
                                  "email": "%s.%s@example.com",
                                  "password": "StrongPass#2026",
                                  "confirmPassword": "StrongPass#2026",
                                  "phone": "%s",
                                  "addressLine": "Plot 20, Report Colony"
                                }
                                """.formatted(prefix, UUID.randomUUID(), phone)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .get("accessToken").asText();
    }

    @Test
    void cropReportsCsvExportScheduledRemindersIdempotencyAndReadStateWork() throws Exception {
        String tokenA = registerFarmer("rep.a");
        String tokenB = registerFarmer("rep.b");

        MvcResult plotRes = mockMvc.perform(post("/api/v1/plots")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"plotName":"Report Plot","areaValue":3.0,"areaUnit":"ACRE"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long plotId = objectMapper.readTree(plotRes.getResponse().getContentAsString()).get("id").asLong();

        LocalDate todayUtc = LocalDate.now(ZoneOffset.UTC);
        LocalDate planted30DaysAgo = todayUtc.minusDays(30);
        LocalDate harvestIn3Days = todayUtc.plusDays(3);

        // Active crop due for harvest, pest check, and initial fertilizer check
        MvcResult crop1Res = mockMvc.perform(post("/api/v1/crops")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "plotId": %d,
                                  "cropName": "Wheat",
                                  "variety": "HD-2967",
                                  "plantedAreaValue": 2.0,
                                  "plantedAreaUnit": "ACRE",
                                  "plantingDate": "%s",
                                  "expectedHarvestDate": "%s",
                                  "status": "ACTIVE"
                                }
                                """.formatted(plotId, planted30DaysAgo, harvestIn3Days)))
                .andExpect(status().isCreated())
                .andReturn();
        long crop1Id = objectMapper.readTree(crop1Res.getResponse().getContentAsString()).get("id").asLong();

        // Second older harvested crop (outside date filter)
        mockMvc.perform(post("/api/v1/crops")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "plotId": %d,
                                  "cropName": "=FormulaCrop",
                                  "plantedAreaValue": 1.0,
                                  "plantedAreaUnit": "ACRE",
                                  "plantingDate": "2025-06-01",
                                  "actualHarvestDate": "2025-10-01",
                                  "status": "HARVESTED"
                                }
                                """.formatted(plotId)))
                .andExpect(status().isCreated());

        // Schedule irrigation tomorrow
        mockMvc.perform(post("/api/v1/crops/" + crop1Id + "/irrigations")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "scheduledDate": "%s",
                                  "waterAmountLiters": 900,
                                  "irrigationMethod": "Drip"
                                }
                                """.formatted(todayUtc.plusDays(1))))
                .andExpect(status().isCreated());

        // 1. Filtered JSON crop report
        mockMvc.perform(get("/api/v1/reports/crops?status=ACTIVE&fromDate=" + planted30DaysAgo.minusDays(1))
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCrops").value(1))
                .andExpect(jsonPath("$.rows[0].cropName").value("Wheat"));

        // 2. CSV export matches unfiltered & formula-safe escaping
        MvcResult csvRes = mockMvc.perform(get("/api/v1/reports/crops/export?format=csv")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("crop-report.csv")))
                .andReturn();
        String csvBody = csvRes.getResponse().getContentAsString();
        assertThat(csvBody).contains("Wheat");
        assertThat(csvBody).contains("'=FormulaCrop");

        // Farmer B report is isolated
        mockMvc.perform(get("/api/v1/reports/crops")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCrops").value(0));

        // 3. Scheduled reminder generation is idempotent
        int firstRun = reminderScheduler.generateDueReminders(todayUtc);
        assertThat(firstRun).isGreaterThanOrEqualTo(4);

        int secondRun = reminderScheduler.generateDueReminders(todayUtc);
        assertThat(secondRun).isEqualTo(0);

        // 4. List notifications for Farmer A (4 reminders: irrigation, harvest, pest, fertilizer)
        MvcResult notifRes = mockMvc.perform(get("/api/v1/notifications?unreadOnly=true")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(4))
                .andReturn();

        JsonNode notifJson = objectMapper.readTree(notifRes.getResponse().getContentAsString());
        long notifId = notifJson.get("page").get("items").get(0).get("id").asLong();

        // Farmer B cannot mark Farmer A's notification read
        mockMvc.perform(patch("/api/v1/notifications/" + notifId + "/read")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/v1/notifications/" + notifId + "/read")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true));

        mockMvc.perform(patch("/api/v1/notifications/read-all")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/notifications?unreadOnly=true")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));
    }
}
