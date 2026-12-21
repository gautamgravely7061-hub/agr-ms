package com.agrms.backend.dto.weather;

import com.agrms.backend.entity.enums.AlertSeverity;
import com.agrms.backend.entity.enums.WeatherAlertType;
import java.time.Instant;

public record WeatherAlertResponse(
        Long id,
        WeatherAlertType alertType,
        AlertSeverity severity,
        String title,
        String description,
        String thresholdDetails,
        Instant validFrom,
        Instant validUntil,
        boolean demo,
        Instant acknowledgedAt) {}
