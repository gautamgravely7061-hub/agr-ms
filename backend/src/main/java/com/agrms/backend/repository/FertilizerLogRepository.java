package com.agrms.backend.repository;

import com.agrms.backend.entity.FertilizerLogEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FertilizerLogRepository extends JpaRepository<FertilizerLogEntity, Long> {
    List<FertilizerLogEntity> findByCropIdOrderByAppliedAtDescCreatedAtDesc(Long cropId);
    List<FertilizerLogEntity> findByCropIdIn(Collection<Long> cropIds);
    Optional<FertilizerLogEntity> findByIdAndCropId(Long id, Long cropId);
}
