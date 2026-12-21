package com.agrms.backend.controller;

import com.agrms.backend.security.AuthenticatedUser;
import java.time.Instant;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminPingController {

    @GetMapping("/ping")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> ping(@AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(Map.of(
                "status", "OK",
                "adminEmail", principal.getEmail(),
                "role", principal.getRole().name(),
                "timestamp", Instant.now().toString()));
    }
}
