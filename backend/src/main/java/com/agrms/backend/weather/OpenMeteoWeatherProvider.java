package com.agrms.backend.weather;

import com.agrms.backend.exception.WeatherProviderUnavailableException;
import com.agrms.backend.weather.WeatherProviderData.CurrentConditions;
import com.agrms.backend.weather.WeatherProviderData.DailyForecast;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class OpenMeteoWeatherProvider implements WeatherProvider {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String baseUrl;

    public OpenMeteoWeatherProvider(
            ObjectMapper objectMapper,
            @Value("${app.weather.open-meteo.base-url:https://api.open-meteo.com/v1/forecast}") String baseUrl,
            @Value("${app.weather.connect-timeout-ms:3000}") int connectTimeoutMs,
            @Value("${app.weather.read-timeout-ms:5000}") int readTimeoutMs) {
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl;

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(connectTimeoutMs));
        requestFactory.setReadTimeout(Duration.ofMillis(readTimeoutMs));

        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public String providerName() {
        return "OPEN_METEO";
    }

    @Override
    public WeatherProviderData fetchWeather(BigDecimal latitude, BigDecimal longitude) {
        String url = String.format(
                "%s?latitude=%s&longitude=%s&current=temperature_2m,relative_humidity_2m,precipitation,wind_speed_10m,weather_code"
                        + "&daily=temperature_2m_min,temperature_2m_max,precipitation_sum,weather_code&forecast_days=7&timezone=auto",
                baseUrl, latitude.toPlainString(), longitude.toPlainString());

        try {
            String rawJson = restClient.get()
                    .uri(url)
                    .retrieve()
                    .body(String.class);

            if (rawJson == null || rawJson.isBlank()) {
                throw new WeatherProviderUnavailableException("Weather provider returned an empty response.");
            }
            return parseResponse(rawJson);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 429) {
                throw new WeatherProviderUnavailableException("Weather provider rate limit exceeded.", ex);
            }
            throw new WeatherProviderUnavailableException(
                    "Weather provider returned HTTP " + ex.getStatusCode().value(), ex);
        } catch (RestClientException ex) {
            throw new WeatherProviderUnavailableException("Weather provider request failed or timed out.", ex);
        }
    }

    private WeatherProviderData parseResponse(String rawJson) {
        try {
            JsonNode root = objectMapper.readTree(rawJson);
            String timezone = root.path("timezone").asText("UTC");

            JsonNode cur = root.path("current");
            CurrentConditions current = new CurrentConditions(
                    decimalOrNull(cur.get("temperature_2m")),
                    decimalOrNull(cur.get("relative_humidity_2m")),
                    decimalOrNull(cur.get("precipitation")),
                    decimalOrNull(cur.get("wind_speed_10m")),
                    describeWmoCode(cur.path("weather_code").asInt(-1)));

            JsonNode daily = root.path("daily");
            JsonNode dates = daily.path("time");
            JsonNode mins = daily.path("temperature_2m_min");
            JsonNode maxs = daily.path("temperature_2m_max");
            JsonNode rains = daily.path("precipitation_sum");
            JsonNode codes = daily.path("weather_code");

            List<DailyForecast> forecasts = new ArrayList<>();
            for (int i = 0; i < dates.size(); i++) {
                forecasts.add(new DailyForecast(
                        LocalDate.parse(dates.get(i).asText()),
                        decimalOrNull(mins.get(i)),
                        decimalOrNull(maxs.get(i)),
                        decimalOrNull(rains.get(i)),
                        describeWmoCode(codes.has(i) ? codes.get(i).asInt(-1) : -1)));
            }

            return new WeatherProviderData(providerName(), timezone, current, forecasts, rawJson);
        } catch (Exception ex) {
            throw new WeatherProviderUnavailableException("Failed to parse weather provider payload.", ex);
        }
    }

    private BigDecimal decimalOrNull(JsonNode node) {
        if (node == null || node.isNull() || !node.isNumber()) {
            return null;
        }
        return node.decimalValue();
    }

    private String describeWmoCode(int code) {
        return switch (code) {
            case 0 -> "Clear sky";
            case 1, 2, 3 -> "Partly cloudy";
            case 45, 48 -> "Fog";
            case 51, 53, 55, 56, 57 -> "Drizzle";
            case 61, 63, 66 -> "Rain";
            case 65, 67 -> "Heavy rain";
            case 71, 73, 75, 77 -> "Snow";
            case 80, 81, 82 -> "Rain showers";
            case 95, 96, 99 -> "Thunderstorm";
            default -> "Variable conditions";
        };
    }
}
