package com.agrms.backend.ml;

import com.agrms.backend.exception.MlServiceUnavailableException;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Typed HTTP client for the Python FastAPI ML service with bounded timeouts,
 * single retry for safe idempotent prediction calls, and a cooldown circuit breaker.
 */
@Component
public class HttpMlServiceClient implements MlServiceClient {

    private static final Logger log = LoggerFactory.getLogger(HttpMlServiceClient.class);

    private final RestClient restClient;
    private final String baseUrl;
    private final int failureThreshold;
    private final long openSeconds;
    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);
    private volatile Instant circuitOpenUntil = Instant.MIN;

    public HttpMlServiceClient(
            @Value("${app.ml-service.base-url:http://127.0.0.1:8001}") String baseUrl,
            @Value("${app.ml-service.connect-timeout-ms:3000}") int connectTimeoutMs,
            @Value("${app.ml-service.read-timeout-ms:6000}") int readTimeoutMs,
            @Value("${app.ml-service.circuit-breaker.failure-threshold:3}") int failureThreshold,
            @Value("${app.ml-service.circuit-breaker.open-seconds:30}") long openSeconds) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(connectTimeoutMs));
        factory.setReadTimeout(Duration.ofMillis(readTimeoutMs));

        String trimmedUrl = baseUrl == null ? "" : baseUrl.trim();
        if (!trimmedUrl.isEmpty() && !trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://")) {
            trimmedUrl = "http://" + trimmedUrl;
        }
        if (trimmedUrl.endsWith("/")) {
            trimmedUrl = trimmedUrl.substring(0, trimmedUrl.length() - 1);
        }

        this.baseUrl = trimmedUrl;
        this.restClient = RestClient.builder()
                .baseUrl(trimmedUrl)
                .requestFactory(factory)
                .build();
        this.failureThreshold = Math.max(1, failureThreshold);
        this.openSeconds = Math.max(1, openSeconds);
        log.info("Configured Python ML microservice client at {}", this.baseUrl);
    }

    @Override
    public MlCropResponse predictCrop(MlCropRequest request) {
        return executeWithResilience(() -> postJson("/predict/crop", request, MlCropResponse.class));
    }

    @Override
    public MlFertilizerResponse recommendFertilizer(MlFertilizerRequest request) {
        return executeWithResilience(() -> postJson("/recommend/fertilizer", request, MlFertilizerResponse.class));
    }

    @Override
    public MlIrrigationResponse recommendIrrigation(MlIrrigationRequest request) {
        return executeWithResilience(() -> postJson("/recommend/irrigation", request, MlIrrigationResponse.class));
    }

    public boolean isCircuitOpen() {
        return Instant.now().isBefore(circuitOpenUntil);
    }

    private boolean tryHealthProbe() {
        try {
            String body = restClient.get()
                    .uri("/health")
                    .retrieve()
                    .body(String.class);
            boolean healthy = body != null && !body.isBlank();
            if (healthy) {
                consecutiveFailures.set(0);
                circuitOpenUntil = Instant.MIN;
                log.info("Python ML microservice at {} recovered after health probe.", baseUrl);
            }
            return healthy;
        } catch (RestClientException ex) {
            return false;
        }
    }

    private <T> T postJson(String path, Object body, Class<T> responseType) {
        return restClient.post()
                .uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(responseType);
    }

    private <T> T executeWithResilience(Supplier<T> call) {
        if (isCircuitOpen() && !tryHealthProbe()) {
            log.warn("Python ML circuit breaker open for {}; returning fallback.", baseUrl);
            throw new MlServiceUnavailableException("ML service circuit breaker is open; using fallback.");
        }

        MlServiceUnavailableException lastError = null;
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                T result = call.get();
                if (result == null) {
                    throw new MlServiceUnavailableException("ML service returned empty response.");
                }
                consecutiveFailures.set(0);
                circuitOpenUntil = Instant.MIN;
                return result;
            } catch (RestClientResponseException ex) {
                int code = ex.getStatusCode().value();
                if (code == 400 || code == 422) {
                    throw new IllegalArgumentException(
                            "Invalid input rejected by ML service: " + ex.getResponseBodyAsString());
                }
                log.warn("ML service HTTP {} from {} (attempt {}): {}", code, baseUrl, attempt, ex.getResponseBodyAsString());
                lastError = new MlServiceUnavailableException("ML service returned HTTP " + code, ex);
            } catch (RestClientException ex) {
                log.warn("ML service connection/timeout failure calling {} (attempt {}): {}", baseUrl, attempt, ex.getMessage());
                lastError = new MlServiceUnavailableException(
                        "ML service at " + baseUrl + " failed or timed out: " + ex.getMessage(), ex);
            }
        }

        int failures = consecutiveFailures.incrementAndGet();
        if (failures >= failureThreshold) {
            circuitOpenUntil = Instant.now().plusSeconds(openSeconds);
            log.warn("Opened ML circuit breaker for {}s after {} consecutive failures.", openSeconds, failures);
        }
        throw lastError;
    }
}
