package com.agrms.backend.controller;

import com.agrms.backend.dto.dashboard.FarmerDashboardResponse;
import com.agrms.backend.security.AuthenticatedUser;
import com.agrms.backend.service.FarmerDashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/farmer")
@PreAuthorize("hasRole('FARMER')")
public class FarmerDashboardController {

    private final FarmerDashboardService farmerDashboardService;

    public FarmerDashboardController(FarmerDashboardService farmerDashboardService) {
        this.farmerDashboardService = farmerDashboardService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<FarmerDashboardResponse> getDashboard(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(farmerDashboardService.getDashboard(principal.getUserId()));
    }
}
