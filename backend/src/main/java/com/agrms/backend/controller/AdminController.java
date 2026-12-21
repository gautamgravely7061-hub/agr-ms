package com.agrms.backend.controller;

import com.agrms.backend.dto.admin.*;
import com.agrms.backend.dto.common.PagedResponse;
import com.agrms.backend.entity.enums.AccountStatus;
import com.agrms.backend.entity.enums.RecommendationType;
import com.agrms.backend.security.AuthenticatedUser;
import com.agrms.backend.service.AdminService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/overview")
    public ResponseEntity<AdminOverviewResponse> getOverview() {
        return ResponseEntity.ok(adminService.getOverview());
    }

    @GetMapping("/farmers")
    public ResponseEntity<PagedResponse<AdminFarmerSummaryResponse>> listFarmers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(adminService.listFarmers(search, status, page, size));
    }

    @PutMapping("/farmers/{userId}")
    public ResponseEntity<AdminFarmerSummaryResponse> updateFarmer(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long userId,
            @Valid @RequestBody AdminUpdateFarmerRequest request) {
        return ResponseEntity.ok(adminService.updateFarmer(principal.getUserId(), userId, request));
    }

    @PatchMapping("/farmers/{userId}/status")
    public ResponseEntity<AdminFarmerSummaryResponse> updateFarmerStatus(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long userId,
            @Valid @RequestBody AdminFarmerStatusRequest request) {
        return ResponseEntity.ok(adminService.updateFarmerStatus(principal.getUserId(), userId, request));
    }

    @DeleteMapping("/farmers/{userId}")
    public ResponseEntity<Void> deleteFarmer(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long userId) {
        adminService.deleteFarmer(principal.getUserId(), userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/master-crops")
    public ResponseEntity<List<AdminMasterCropResponse>> listMasterCrops() {
        return ResponseEntity.ok(adminService.listAllMasterCrops());
    }

    @PostMapping("/master-crops")
    public ResponseEntity<AdminMasterCropResponse> createMasterCrop(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody AdminMasterCropRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.createMasterCrop(principal.getUserId(), request));
    }

    @PutMapping("/master-crops/{id}")
    public ResponseEntity<AdminMasterCropResponse> updateMasterCrop(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long id,
            @Valid @RequestBody AdminMasterCropRequest request) {
        return ResponseEntity.ok(adminService.updateMasterCrop(principal.getUserId(), id, request));
    }

    @GetMapping("/diseases-pests")
    public ResponseEntity<List<AdminDiseasePestResponse>> listDiseasesPests() {
        return ResponseEntity.ok(adminService.listAllDiseasesPests());
    }

    @PostMapping("/diseases-pests")
    public ResponseEntity<AdminDiseasePestResponse> createDiseasePest(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody AdminDiseasePestRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.createDiseasePest(principal.getUserId(), request));
    }

    @PutMapping("/diseases-pests/{id}")
    public ResponseEntity<AdminDiseasePestResponse> updateDiseasePest(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long id,
            @Valid @RequestBody AdminDiseasePestRequest request) {
        return ResponseEntity.ok(adminService.updateDiseasePest(principal.getUserId(), id, request));
    }

    @GetMapping("/recommendations")
    public ResponseEntity<PagedResponse<AdminRecommendationAuditResponse>> listRecommendations(
            @RequestParam(required = false) RecommendationType recType,
            @RequestParam(required = false) Boolean fallbackOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(
                adminService.listRecommendationsAudit(recType, fallbackOnly, page, size));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<PagedResponse<AdminAuditLogResponse>> listAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.listAuditLogs(page, size));
    }
}
