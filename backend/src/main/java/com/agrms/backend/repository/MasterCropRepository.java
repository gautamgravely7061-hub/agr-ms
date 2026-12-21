package com.agrms.backend.repository;

import com.agrms.backend.entity.MasterCropEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MasterCropRepository extends JpaRepository<MasterCropEntity, Long> {
    List<MasterCropEntity> findByActiveTrueOrderByCropNameAsc();
    List<MasterCropEntity> findAllByOrderByCropNameAsc();
    Optional<MasterCropEntity> findByCropNameIgnoreCase(String cropName);
    boolean existsByCropNameIgnoreCase(String cropName);
}
