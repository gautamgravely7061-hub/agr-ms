package com.agrms.backend.controller;

import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class HealthController {

    private final String serviceName;
    private final String appVersion;

    public HealthController(
            @Value("${spring.application.name}") String serviceName,
            @Value("${app.version}") String appVersion) {
        this.serviceName = serviceName;
        this.appVersion = appVersion;
    }

    @GetMapping("/health")
    public HealthStatus health() {
        return new HealthStatus("UP", serviceName, appVersion, Instant.now().toString());
    }

    public record HealthStatus(String status, String service, String version, String timestamp) {}
}
