package com.agrms.backend.controller;

import com.agrms.backend.dto.crop.MasterCropOptionResponse;
import com.agrms.backend.dto.monitoring.DiseasePestReferenceResponse;
import com.agrms.backend.dto.soil.SoilBenchmarkResponse;
import com.agrms.backend.entity.enums.DiseasePestEntryType;
import com.agrms.backend.service.CropService;
import com.agrms.backend.service.MonitoringService;
import com.agrms.backend.service.SoilService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reference")
public class ReferenceLookupController {

    private final CropService cropService;
    private final SoilService soilService;
    private final MonitoringService monitoringService;

    public ReferenceLookupController(
            CropService cropService,
            SoilService soilService,
            MonitoringService monitoringService) {
        this.cropService = cropService;
        this.soilService = soilService;
        this.monitoringService = monitoringService;
    }

    @GetMapping("/master-crops")
    @PreAuthorize("hasAnyRole('FARMER', 'ADMIN')")
    public ResponseEntity<List<MasterCropOptionResponse>> listMasterCrops() {
        return ResponseEntity.ok(cropService.listMasterCropOptions());
    }

    @GetMapping("/soil-benchmarks")
    @PreAuthorize("hasAnyRole('FARMER', 'ADMIN')")
    public ResponseEntity<List<SoilBenchmarkResponse>> listSoilBenchmarks() {
        return ResponseEntity.ok(soilService.listBenchmarks(false));
    }

    @GetMapping("/diseases-pests")
    @PreAuthorize("hasAnyRole('FARMER', 'ADMIN')")
    public ResponseEntity<List<DiseasePestReferenceResponse>> searchDiseasesAndPests(
            @RequestParam(required = false) DiseasePestEntryType entryType,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(monitoringService.searchDiseasePestReference(entryType, search));
    }
}
