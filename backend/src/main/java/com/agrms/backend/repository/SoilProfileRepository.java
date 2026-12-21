package com.agrms.backend.repository;

import com.agrms.backend.entity.SoilProfileEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SoilProfileRepository extends JpaRepository<SoilProfileEntity, Long> {
    Optional<SoilProfileEntity> findByPlotIdAndPlotFarmerUserId(Long plotId, Long userId);
}
