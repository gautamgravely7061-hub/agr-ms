package com.agrms.backend.controller;

import com.agrms.backend.dto.weather.WeatherAlertResponse;
import com.agrms.backend.dto.weather.WeatherOverviewResponse;
import com.agrms.backend.security.AuthenticatedUser;
import com.agrms.backend.service.WeatherService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/weather")
@PreAuthorize("hasRole('FARMER')")
public class WeatherController {

    private final WeatherService weatherService;

    public WeatherController(WeatherService weatherService) {
        this.weatherService = weatherService;
    }

    @GetMapping("/overview")
    public ResponseEntity<WeatherOverviewResponse> getOverview(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(required = false) Long plotId,
            @RequestParam(defaultValue = "false") boolean refresh) {
        return ResponseEntity.ok(weatherService.getOverview(principal.getUserId(), plotId, refresh));
    }

    @GetMapping("/alerts")
    public ResponseEntity<List<WeatherAlertResponse>> listAlerts(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(weatherService.listAlerts(principal.getUserId()));
    }

    @PatchMapping("/alerts/{alertId}/acknowledge")
    public ResponseEntity<WeatherAlertResponse> acknowledgeAlert(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long alertId) {
        return ResponseEntity.ok(weatherService.acknowledgeAlert(principal.getUserId(), alertId));
    }
}
