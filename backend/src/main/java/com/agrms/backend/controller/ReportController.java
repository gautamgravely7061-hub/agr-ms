package com.agrms.backend.controller;

import com.agrms.backend.dto.report.CropReportResponse;
import com.agrms.backend.entity.enums.CropStatus;
import com.agrms.backend.security.AuthenticatedUser;
import com.agrms.backend.service.ReportService;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
@PreAuthorize("hasRole('FARMER')")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/crops")
    public ResponseEntity<CropReportResponse> getCropReport(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) CropStatus status,
            @RequestParam(required = false) Long plotId) {
        return ResponseEntity.ok(
                reportService.generateCropReport(principal.getUserId(), fromDate, toDate, status, plotId));
    }

    @GetMapping("/crops/export")
    public ResponseEntity<byte[]> exportCropReportCsv(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) CropStatus status,
            @RequestParam(required = false) Long plotId,
            @RequestParam(defaultValue = "csv") String format) {
        if (!"csv".equalsIgnoreCase(format)) {
            throw new IllegalArgumentException("Only CSV export format is currently supported.");
        }
        String csv = reportService.exportCropReportCsv(principal.getUserId(), fromDate, toDate, status, plotId);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("crop-report.csv").build().toString())
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }
}
