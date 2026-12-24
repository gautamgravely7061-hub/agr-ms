package com.agrms.backend.repository;

import com.agrms.backend.entity.CropMonitoringLogEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CropMonitoringLogRepository extends JpaRepository<CropMonitoringLogEntity, Long> {
    List<CropMonitoringLogEntity> findByCropIdOrderByObservedAtDescIdDesc(Long cropId);
    List<CropMonitoringLogEntity> findByCropIdIn(Collection<Long> cropIds);
    Optional<CropMonitoringLogEntity> findByIdAndCropFarmerUserId(Long id, Long userId);
}
