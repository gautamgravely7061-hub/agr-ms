package com.agrms.backend.service;

import com.agrms.backend.dto.profile.ProfileResponse;
import com.agrms.backend.dto.profile.UpdateProfileRequest;
import com.agrms.backend.entity.FarmerProfileEntity;
import com.agrms.backend.entity.UserEntity;
import com.agrms.backend.entity.enums.UserRole;
import com.agrms.backend.exception.ResourceNotFoundException;
import com.agrms.backend.repository.FarmerProfileRepository;
import com.agrms.backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    private final UserRepository userRepository;
    private final FarmerProfileRepository farmerProfileRepository;
    private final AuditService auditService;

    public ProfileService(
            UserRepository userRepository,
            FarmerProfileRepository farmerProfileRepository,
            AuditService auditService) {
        this.userRepository = userRepository;
        this.farmerProfileRepository = farmerProfileRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public ProfileResponse getMyProfile(Long authenticatedUserId) {
        UserEntity user = userRepository.findById(authenticatedUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        if (user.getRole() == UserRole.ADMIN) {
            return new ProfileResponse(
                    user.getId(),
                    user.getEmail(),
                    user.getRole(),
                    user.getStatus(),
                    null,
                    "Administrator",
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    "en");
        }

        FarmerProfileEntity profile = farmerProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Farmer profile not found."));

        return toProfileResponse(user, profile);
    }

    @Transactional
    public ProfileResponse updateMyProfile(Long authenticatedUserId, UpdateProfileRequest request) {
        UserEntity user = userRepository.findById(authenticatedUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        if (user.getRole() != UserRole.FARMER) {
            throw new IllegalArgumentException("Only farmer profiles support farm profile updates.");
        }

        FarmerProfileEntity profile = farmerProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Farmer profile not found."));

        profile.setFullName(request.fullName().trim());
        profile.setPhone(trimToNull(request.phone()));
        profile.setAddressLine(trimToNull(request.addressLine()));
        profile.setDistrict(trimToNull(request.district()));
        profile.setState(trimToNull(request.state()));
        if (request.country() != null && !request.country().isBlank()) {
            profile.setCountry(request.country().trim());
        }
        profile.setLatitude(request.latitude());
        profile.setLongitude(request.longitude());
        if (request.primaryLanguage() != null && !request.primaryLanguage().isBlank()) {
            profile.setPrimaryLanguage(request.primaryLanguage().trim());
        }

        farmerProfileRepository.save(profile);
        auditService.record(user, "PROFILE_UPDATE", "FARMER_PROFILE", String.valueOf(profile.getId()), null);
        return toProfileResponse(user, profile);
    }

    private ProfileResponse toProfileResponse(UserEntity user, FarmerProfileEntity profile) {
        return new ProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getRole(),
                user.getStatus(),
                profile.getId(),
                profile.getFullName(),
                profile.getPhone(),
                profile.getAddressLine(),
                profile.getDistrict(),
                profile.getState(),
                profile.getCountry(),
                profile.getLatitude(),
                profile.getLongitude(),
                profile.getPrimaryLanguage());
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
