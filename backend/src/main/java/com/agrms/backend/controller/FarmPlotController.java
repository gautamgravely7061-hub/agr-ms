package com.agrms.backend.controller;

import com.agrms.backend.dto.plot.FarmPlotRequest;
import com.agrms.backend.dto.plot.FarmPlotResponse;
import com.agrms.backend.security.AuthenticatedUser;
import com.agrms.backend.service.FarmPlotService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/plots")
@PreAuthorize("hasRole('FARMER')")
public class FarmPlotController {

    private final FarmPlotService farmPlotService;

    public FarmPlotController(FarmPlotService farmPlotService) {
        this.farmPlotService = farmPlotService;
    }

    @GetMapping
    public ResponseEntity<List<FarmPlotResponse>> listMyPlots(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(farmPlotService.listMyPlots(principal.getUserId()));
    }

    @PostMapping
    public ResponseEntity<FarmPlotResponse> createPlot(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody FarmPlotRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(farmPlotService.createPlot(principal.getUserId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<FarmPlotResponse> updatePlot(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long id,
            @Valid @RequestBody FarmPlotRequest request) {
        return ResponseEntity.ok(farmPlotService.updatePlot(principal.getUserId(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePlot(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long id) {
        farmPlotService.deletePlot(principal.getUserId(), id);
        return ResponseEntity.noContent().build();
    }
}
