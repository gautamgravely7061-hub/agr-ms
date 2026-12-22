package com.agrms.backend.controller;

import com.agrms.backend.dto.common.PagedResponse;
import com.agrms.backend.dto.recommendation.*;
import com.agrms.backend.entity.enums.RecommendationType;
import com.agrms.backend.security.AuthenticatedUser;
import com.agrms.backend.service.RecommendationService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/recommendations")
@PreAuthorize("hasRole('FARMER')")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @PostMapping("/crop")
    public ResponseEntity<RecommendationResponse> recommendCrop(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody CropRecommendationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(recommendationService.recommendCrop(principal.getUserId(), request));
    }

    @PostMapping("/fertilizer")
    public ResponseEntity<RecommendationResponse> recommendFertilizer(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody FertilizerRecommendationApiRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(recommendationService.recommendFertilizer(principal.getUserId(), request));
    }

    @PostMapping("/irrigation")
    public ResponseEntity<RecommendationResponse> recommendIrrigation(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody IrrigationRecommendationApiRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(recommendationService.recommendIrrigation(principal.getUserId(), request));
    }

    @GetMapping("/history")
    public ResponseEntity<PagedResponse<RecommendationResponse>> listHistory(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(required = false) RecommendationType recType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().mustRevalidate())
                .body(recommendationService.listHistory(principal.getUserId(), recType, page, size));
    }
}
