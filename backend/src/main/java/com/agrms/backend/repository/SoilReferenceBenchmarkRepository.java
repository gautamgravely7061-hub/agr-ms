package com.agrms.backend.repository;

import com.agrms.backend.entity.SoilReferenceBenchmarkEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SoilReferenceBenchmarkRepository extends JpaRepository<SoilReferenceBenchmarkEntity, Long> {
    List<SoilReferenceBenchmarkEntity> findByActiveTrueOrderBySoilTypeAsc();
    List<SoilReferenceBenchmarkEntity> findAllByOrderBySoilTypeAsc();
    Optional<SoilReferenceBenchmarkEntity> findBySoilTypeIgnoreCase(String soilType);
    boolean existsBySoilTypeIgnoreCase(String soilType);
}
