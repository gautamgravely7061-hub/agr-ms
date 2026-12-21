package com.agrms.backend.repository;

import com.agrms.backend.entity.WeatherAlertEntity;
import com.agrms.backend.entity.enums.WeatherAlertType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WeatherAlertRepository extends JpaRepository<WeatherAlertEntity, Long> {
    long countByFarmerIdAndAcknowledgedAtIsNull(Long farmerId);
    List<WeatherAlertEntity> findByFarmerIdOrderByValidFromDescCreatedAtDesc(Long farmerId);
    Optional<WeatherAlertEntity> findByIdAndFarmerUserId(Long id, Long userId);
    boolean existsByFarmerIdAndAlertTypeAndAcknowledgedAtIsNullAndValidUntilAfter(
            Long farmerId, WeatherAlertType alertType, Instant now);
}
