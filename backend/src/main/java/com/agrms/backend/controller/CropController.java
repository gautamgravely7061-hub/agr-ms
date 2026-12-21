package com.agrms.backend.controller;

import com.agrms.backend.dto.common.PagedResponse;
import com.agrms.backend.dto.crop.*;
import com.agrms.backend.entity.enums.CropStatus;
import com.agrms.backend.security.AuthenticatedUser;
import com.agrms.backend.service.CropService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/crops")
@PreAuthorize("hasRole('FARMER')")
public class CropController {

    private final CropService cropService;

    public CropController(CropService cropService) {
        this.cropService = cropService;
    }

    @GetMapping
    public ResponseEntity<PagedResponse<CropSummaryResponse>> listCrops(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) CropStatus status,
            @RequestParam(required = false) Long plotId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(
                cropService.listCrops(principal.getUserId(), search, status, plotId, page, size));
    }

    @PostMapping
    public ResponseEntity<CropSummaryResponse> createCrop(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody CropRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(cropService.createCrop(principal.getUserId(), request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CropDetailResponse> getCropDetail(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long id) {
        return ResponseEntity.ok(cropService.getCropDetail(principal.getUserId(), id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CropSummaryResponse> updateCrop(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long id,
            @Valid @RequestBody CropRequest request) {
        return ResponseEntity.ok(cropService.updateCrop(principal.getUserId(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCrop(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long id) {
        cropService.deleteCrop(principal.getUserId(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/fertilizers")
    public ResponseEntity<FertilizerLogResponse> addFertilizerLog(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long id,
            @Valid @RequestBody FertilizerLogRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(cropService.addFertilizerLog(principal.getUserId(), id, request));
    }

    @DeleteMapping("/{id}/fertilizers/{logId}")
    public ResponseEntity<Void> deleteFertilizerLog(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long id,
            @PathVariable Long logId) {
        cropService.deleteFertilizerLog(principal.getUserId(), id, logId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/irrigations")
    public ResponseEntity<java.util.List<FarmerIrrigationScheduleResponse>> listAllIrrigations(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(
                cropService.listAllMyIrrigationSchedules(principal.getUserId()));
    }

    @PostMapping("/{id}/irrigations")
    public ResponseEntity<IrrigationScheduleResponse> addIrrigationSchedule(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long id,
            @Valid @RequestBody IrrigationScheduleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(cropService.addIrrigationSchedule(principal.getUserId(), id, request));
    }

    @PatchMapping("/{id}/irrigations/{scheduleId}")
    public ResponseEntity<IrrigationScheduleResponse> updateIrrigationStatus(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long id,
            @PathVariable Long scheduleId,
            @Valid @RequestBody IrrigationStatusUpdateRequest request) {
        return ResponseEntity.ok(
                cropService.updateIrrigationStatus(principal.getUserId(), id, scheduleId, request));
    }

    @DeleteMapping("/{id}/irrigations/{scheduleId}")
    public ResponseEntity<Void> deleteIrrigationSchedule(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long id,
            @PathVariable Long scheduleId) {
        cropService.deleteIrrigationSchedule(principal.getUserId(), id, scheduleId);
        return ResponseEntity.noContent().build();
    }
}
