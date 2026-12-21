package com.agrms.backend.controller;

import com.agrms.backend.dto.profile.ProfileResponse;
import com.agrms.backend.dto.profile.UpdateProfileRequest;
import com.agrms.backend.security.AuthenticatedUser;
import com.agrms.backend.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/me/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('FARMER', 'ADMIN')")
    public ResponseEntity<ProfileResponse> getMyProfile(@AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(profileService.getMyProfile(principal.getUserId()));
    }

    @PutMapping
    @PreAuthorize("hasRole('FARMER')")
    public ResponseEntity<ProfileResponse> updateMyProfile(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(profileService.updateMyProfile(principal.getUserId(), request));
    }
}
