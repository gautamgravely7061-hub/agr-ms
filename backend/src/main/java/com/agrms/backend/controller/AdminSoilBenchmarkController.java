package com.agrms.backend.controller;

import com.agrms.backend.dto.soil.SoilBenchmarkRequest;
import com.agrms.backend.dto.soil.SoilBenchmarkResponse;
import com.agrms.backend.security.AuthenticatedUser;
import com.agrms.backend.service.SoilService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/soil-benchmarks")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSoilBenchmarkController {

    private final SoilService soilService;

    public AdminSoilBenchmarkController(SoilService soilService) {
        this.soilService = soilService;
    }

    @GetMapping
    public ResponseEntity<List<SoilBenchmarkResponse>> listAll() {
        return ResponseEntity.ok(soilService.listBenchmarks(true));
    }

    @PostMapping
    public ResponseEntity<SoilBenchmarkResponse> create(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody SoilBenchmarkRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(soilService.createBenchmark(principal.getUserId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SoilBenchmarkResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody SoilBenchmarkRequest request) {
        return ResponseEntity.ok(soilService.updateBenchmark(id, request));
    }
}
