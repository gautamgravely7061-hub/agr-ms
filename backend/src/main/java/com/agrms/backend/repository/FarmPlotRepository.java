package com.agrms.backend.repository;

import com.agrms.backend.entity.FarmPlotEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FarmPlotRepository extends JpaRepository<FarmPlotEntity, Long> {
    List<FarmPlotEntity> findByFarmerIdOrderByCreatedAtDesc(Long farmerId);
    Optional<FarmPlotEntity> findByIdAndFarmerUserId(Long id, Long userId);
    long countByFarmerId(Long farmerId);
}
