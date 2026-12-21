package com.agrms.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MonitoringAndImageSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static final java.util.concurrent.atomic.AtomicInteger PHONE_SEQ =
            new java.util.concurrent.atomic.AtomicInteger(100);

    private String registerFarmerAndGetToken(String prefix) throws Exception {
        String phone = "940000" + String.format("%04d", PHONE_SEQ.incrementAndGet());
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Monitor Farmer",
                                  "email": "%s.%s@example.com",
                                  "password": "StrongPass#2026",
                                  "confirmPassword": "StrongPass#2026",
                                  "phone": "%s",
                                  "addressLine": "Plot 16, Monitor Lane"
                                }
                                """.formatted(prefix, UUID.randomUUID(), phone)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .get("accessToken").asText();
    }

    private long createPlotAndCrop(String token) throws Exception {
        MvcResult plotRes = mockMvc.perform(post("/api/v1/plots")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"plotName":"North Field","areaValue":2.0,"areaUnit":"ACRE"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long plotId = objectMapper.readTree(plotRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult cropRes = mockMvc.perform(post("/api/v1/crops")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "plotId": %d,
                                  "cropName": "Tomato",
                                  "plantedAreaValue": 1.5,
                                  "plantedAreaUnit": "ACRE",
                                  "plantingDate": "2026-11-10",
                                  "status": "ACTIVE"
                                }
                                """.formatted(plotId)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(cropRes.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void monitoringLogsSecureImageUploadAndAccessControlWork() throws Exception {
        String tokenA = registerFarmerAndGetToken("mon.a");
        String tokenB = registerFarmerAndGetToken("mon.b");
        long cropA = createPlotAndCrop(tokenA);

        // Reference knowledge base search
        mockMvc.perform(get("/api/v1/reference/diseases-pests?entryType=DISEASE&search=blight")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Tomato Late Blight"));

        // Add monitoring log
        MvcResult logRes = mockMvc.perform(post("/api/v1/crops/" + cropA + "/monitoring")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "growthStage": "FLOWERING",
                                  "healthStatus": "MODERATE_STRESS",
                                  "diseaseRefId": 2,
                                  "diseaseObserved": "Lower leaf spots",
                                  "soilMoisturePct": 34.5,
                                  "actionTaken": "Removed affected lower leaves",
                                  "observedAt": "2026-12-09T09:30:00Z",
                                  "notes": "Monitor humidity"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.diseaseRefName").value("Tomato Late Blight"))
                .andReturn();
        long logId = objectMapper.readTree(logRes.getResponse().getContentAsString()).get("id").asLong();

        // Reject spoofed file with PNG extension/MIME but non-PNG bytes
        MockMultipartFile spoofedPng = new MockMultipartFile(
                "file", "evil.png", "image/png", "<html>not-an-image</html>".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/monitoring/" + logId + "/images")
                        .file(spoofedPng)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isBadRequest());

        // Reject disallowed extension
        MockMultipartFile htmlFile = new MockMultipartFile(
                "file", "page.html", "text/html", "<html>x</html>".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/monitoring/" + logId + "/images")
                        .file(htmlFile)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isBadRequest());

        // Reject oversized image (> 5 MB)
        byte[] oversized = new byte[5 * 1024 * 1024 + 64];
        oversized[0] = (byte) 0x89;
        oversized[1] = 'P';
        oversized[2] = 'N';
        oversized[3] = 'G';
        MockMultipartFile bigPng = new MockMultipartFile("file", "big.png", "image/png", oversized);
        mockMvc.perform(multipart("/api/v1/monitoring/" + logId + "/images")
                        .file(bigPng)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isBadRequest());

        // Valid PNG magic bytes upload succeeds
        byte[] validPngBytes = new byte[] { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D };
        MockMultipartFile validPng = new MockMultipartFile(
                "file", "../../leaf spot.png", "image/png", validPngBytes);
        MvcResult uploadRes = mockMvc.perform(multipart("/api/v1/monitoring/" + logId + "/images")
                        .file(validPng)
                        .param("caption", "Leaf inspection")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.caption").value("Leaf inspection"))
                .andReturn();

        JsonNode uploadNode = objectMapper.readTree(uploadRes.getResponse().getContentAsString());
        long imageId = uploadNode.get("id").asLong();
        assertThat(uploadNode.get("originalFilename").asText()).doesNotContain("..");

        // Owner can view image with nosniff header
        mockMvc.perform(get("/api/v1/images/" + imageId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(validPngBytes));

        // Another farmer cannot view or delete the image
        mockMvc.perform(get("/api/v1/images/" + imageId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/images/" + imageId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Chronological history includes uploaded image
        mockMvc.perform(get("/api/v1/crops/" + cropA + "/monitoring")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].images.length()").value(1));
    }
}
