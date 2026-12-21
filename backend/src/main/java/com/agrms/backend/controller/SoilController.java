package com.agrms.backend.controller;

import com.agrms.backend.dto.soil.*;
import com.agrms.backend.security.AuthenticatedUser;
import com.agrms.backend.service.SoilService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/plots/{plotId}")
@PreAuthorize("hasRole('FARMER')")
public class SoilController {

    private final SoilService soilService;

    public SoilController(SoilService soilService) {
        this.soilService = soilService;
    }

    @GetMapping("/soil")
    public ResponseEntity<PlotSoilOverviewResponse> getPlotSoil(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long plotId) {
        return ResponseEntity.ok(soilService.getPlotSoilOverview(principal.getUserId(), plotId));
    }

    @PutMapping("/soil-profile")
    public ResponseEntity<SoilProfileResponse> upsertSoilProfile(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long plotId,
            @Valid @RequestBody SoilProfileRequest request) {
        return ResponseEntity.ok(soilService.upsertSoilProfile(principal.getUserId(), plotId, request));
    }

    @PostMapping("/soil-readings")
    public ResponseEntity<SoilReadingResponse> addSoilReading(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long plotId,
            @Valid @RequestBody SoilReadingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(soilService.addSoilReading(principal.getUserId(), plotId, request));
    }

    @DeleteMapping("/soil-readings/{readingId}")
    public ResponseEntity<Void> deleteSoilReading(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long plotId,
            @PathVariable Long readingId) {
        soilService.deleteSoilReading(principal.getUserId(), plotId, readingId);
        return ResponseEntity.noContent().build();
    }
}
