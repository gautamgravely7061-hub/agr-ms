package com.agrms.backend.repository;

import com.agrms.backend.entity.SoilReadingEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SoilReadingRepository extends JpaRepository<SoilReadingEntity, Long> {
    Optional<SoilReadingEntity> findTopBySoilProfilePlotFarmerIdOrderByMeasuredAtDesc(Long farmerId);
    List<SoilReadingEntity> findBySoilProfileIdOrderByMeasuredAtDescIdDesc(Long soilProfileId);
    Optional<SoilReadingEntity> findByIdAndSoilProfilePlotIdAndSoilProfilePlotFarmerUserId(
            Long id, Long plotId, Long userId);
}
