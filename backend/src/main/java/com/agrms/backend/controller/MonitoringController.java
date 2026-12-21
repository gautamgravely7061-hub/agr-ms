package com.agrms.backend.controller;

import com.agrms.backend.dto.monitoring.CropImageResponse;
import com.agrms.backend.dto.monitoring.MonitoringLogRequest;
import com.agrms.backend.dto.monitoring.MonitoringLogResponse;
import com.agrms.backend.security.AuthenticatedUser;
import com.agrms.backend.service.MonitoringService;
import com.agrms.backend.service.MonitoringService.AuthorizedImageResource;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
public class MonitoringController {

    private final MonitoringService monitoringService;

    public MonitoringController(MonitoringService monitoringService) {
        this.monitoringService = monitoringService;
    }

    @GetMapping("/crops/{cropId}/monitoring")
    @PreAuthorize("hasRole('FARMER')")
    public ResponseEntity<List<MonitoringLogResponse>> listMonitoring(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long cropId) {
        return ResponseEntity.ok(monitoringService.listCropMonitoring(principal.getUserId(), cropId));
    }

    @PostMapping("/crops/{cropId}/monitoring")
    @PreAuthorize("hasRole('FARMER')")
    public ResponseEntity<MonitoringLogResponse> addMonitoring(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long cropId,
            @Valid @RequestBody MonitoringLogRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(monitoringService.addMonitoringLog(principal.getUserId(), cropId, request));
    }

    @DeleteMapping("/crops/{cropId}/monitoring/{logId}")
    @PreAuthorize("hasRole('FARMER')")
    public ResponseEntity<Void> deleteMonitoring(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long cropId,
            @PathVariable Long logId) {
        monitoringService.deleteMonitoringLog(principal.getUserId(), cropId, logId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/monitoring/{logId}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('FARMER')")
    public ResponseEntity<CropImageResponse> uploadImage(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long logId,
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) String caption) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(monitoringService.uploadMonitoringImage(principal.getUserId(), logId, file, caption));
    }

    @GetMapping("/images/{imageId}")
    @PreAuthorize("hasAnyRole('FARMER', 'ADMIN')")
    public ResponseEntity<Resource> viewImage(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long imageId) {
        AuthorizedImageResource image = monitoringService.loadAuthorizedImage(
                principal.getUserId(), principal.getRole(), imageId);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(image.originalFilename()).build().toString())
                .body(image.resource());
    }

    @DeleteMapping("/images/{imageId}")
    @PreAuthorize("hasRole('FARMER')")
    public ResponseEntity<Void> deleteImage(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable Long imageId) {
        monitoringService.deleteImage(principal.getUserId(), imageId);
        return ResponseEntity.noContent().build();
    }
}
