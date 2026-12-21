package com.agrms.backend;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.agrms.backend.exception.WeatherProviderUnavailableException;
import com.agrms.backend.weather.WeatherProvider;
import com.agrms.backend.weather.WeatherProviderData;
import com.agrms.backend.weather.WeatherProviderData.CurrentConditions;
import com.agrms.backend.weather.WeatherProviderData.DailyForecast;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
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
class WeatherModuleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private WeatherProvider weatherProvider;

    @BeforeEach
    void setupProviderName() {
        when(weatherProvider.providerName()).thenReturn("OPEN_METEO");
    }

    private static final java.util.concurrent.atomic.AtomicInteger PHONE_SEQ =
            new java.util.concurrent.atomic.AtomicInteger(100);

    private String registerFarmer(String prefix, boolean withCoords) throws Exception {
        String phone = "980000" + String.format("%04d", PHONE_SEQ.incrementAndGet());
        String body = withCoords
                ? """
                  {
                    "fullName": "Weather Farmer",
                    "email": "%s.%s@example.com",
                    "password": "StrongPass#2026",
                    "confirmPassword": "StrongPass#2026",
                    "phone": "%s",
                    "addressLine": "Plot 24, Pune Climate Zone",
                    "district": "Pune",
                    "state": "Maharashtra",
                    "latitude": 18.520400,
                    "longitude": 73.856700
                  }
                  """.formatted(prefix, UUID.randomUUID(), phone)
                : """
                  {
                    "fullName": "NoCoords Farmer",
                    "email": "%s.%s@example.com",
                    "password": "StrongPass#2026",
                    "confirmPassword": "StrongPass#2026",
                    "phone": "%s",
                    "addressLine": "Plot 25, No Coords Village"
                  }
                  """.formatted(prefix, UUID.randomUUID(), phone);

        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .get("accessToken").asText();
    }

    @Test
    void missingCoordinatesReturnsLocationRequired() throws Exception {
        String token = registerFarmer("wx.nocoord", false);
        mockMvc.perform(get("/api/v1/weather/overview")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.locationConfigured").value(false))
                .andExpect(jsonPath("$.providerStatus").value("LOCATION_REQUIRED"));
    }

    @Test
    void cachingHeavyRainAlertDrySpellAndOutageFallbackWork() throws Exception {
        String tokenA = registerFarmer("wx.a", true);
        String tokenB = registerFarmer("wx.b", true);

        LocalDate today = LocalDate.of(2026, 12, 10);
        WeatherProviderData heavyRainData = new WeatherProviderData(
                "OPEN_METEO",
                "Asia/Kolkata",
                new CurrentConditions(
                        new BigDecimal("25.4"),
                        new BigDecimal("86.0"),
                        new BigDecimal("12.0"),
                        new BigDecimal("22.5"),
                        "Rain"),
                List.of(
                        new DailyForecast(today, new BigDecimal("21.0"), new BigDecimal("28.0"), new BigDecimal("65.0"), "Heavy rain"),
                        new DailyForecast(today.plusDays(1), new BigDecimal("20.0"), new BigDecimal("29.0"), new BigDecimal("0.0"), "Clear sky"),
                        new DailyForecast(today.plusDays(2), new BigDecimal("20.0"), new BigDecimal("30.0"), new BigDecimal("0.0"), "Clear sky"),
                        new DailyForecast(today.plusDays(3), new BigDecimal("20.0"), new BigDecimal("31.0"), new BigDecimal("0.0"), "Clear sky"),
                        new DailyForecast(today.plusDays(4), new BigDecimal("21.0"), new BigDecimal("31.5"), new BigDecimal("0.0"), "Clear sky"),
                        new DailyForecast(today.plusDays(5), new BigDecimal("21.0"), new BigDecimal("32.0"), new BigDecimal("0.0"), "Clear sky")),
                "{\"mock\":true}");

        when(weatherProvider.fetchWeather(any(), any())).thenReturn(heavyRainData);

        // 1. Live fetch creates snapshots + HEAVY_RAIN & DROUGHT alerts
        MvcResult firstRes = mockMvc.perform(get("/api/v1/weather/overview")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.providerStatus").value("LIVE"))
                .andExpect(jsonPath("$.forecast.length()").value(6))
                .andExpect(jsonPath("$.alerts.length()").value(2))
                .andReturn();

        JsonNode firstJson = objectMapper.readTree(firstRes.getResponse().getContentAsString());
        long alertId = firstJson.get("alerts").get(0).get("id").asLong();

        // 2. Second request hits TTL cache without calling provider again
        mockMvc.perform(get("/api/v1/weather/overview")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.providerStatus").value("CACHED"));

        verify(weatherProvider, times(1)).fetchWeather(any(), any());

        // 3. Forced refresh during provider outage falls back gracefully to cached snapshot
        when(weatherProvider.fetchWeather(any(), any()))
                .thenThrow(new WeatherProviderUnavailableException("Simulated timeout"));

        mockMvc.perform(get("/api/v1/weather/overview?refresh=true")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.providerStatus").value("UNAVAILABLE_USING_CACHE"))
                .andExpect(jsonPath("$.staleCacheFallback").value(true))
                .andExpect(jsonPath("$.current.tempCurrentC").value(25.4));

        // 4. Farmer B with no prior cache handles outage cleanly without crash
        mockMvc.perform(get("/api/v1/weather/overview")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.providerStatus").value("UNAVAILABLE_NO_CACHE"))
                .andExpect(jsonPath("$.current").isEmpty());

        // 5. Ownership on alert acknowledgement
        mockMvc.perform(patch("/api/v1/weather/alerts/" + alertId + "/acknowledge")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/v1/weather/alerts/" + alertId + "/acknowledge")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acknowledgedAt").isNotEmpty());
    }
}
