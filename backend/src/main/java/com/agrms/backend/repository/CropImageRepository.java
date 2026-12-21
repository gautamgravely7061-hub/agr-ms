package com.agrms.backend.repository;

import com.agrms.backend.entity.CropImageEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CropImageRepository extends JpaRepository<CropImageEntity, Long> {
    List<CropImageEntity> findByMonitoringLogIdInOrderByUploadedAtDesc(List<Long> monitoringLogIds);
    List<CropImageEntity> findByMonitoringLogIdOrderByUploadedAtDesc(Long monitoringLogId);
    Optional<CropImageEntity> findByIdAndFarmerUserId(Long id, Long userId);
}
