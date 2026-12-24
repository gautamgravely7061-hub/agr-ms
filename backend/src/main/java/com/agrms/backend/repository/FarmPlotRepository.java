package com.agrms.backend.repository;

import com.agrms.backend.entity.FarmPlotEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FarmPlotRepository extends JpaRepository<FarmPlotEntity, Long> {
    List<FarmPlotEntity> findByFarmerIdOrderByCreatedAtDesc(Long farmerId);
    Optional<FarmPlotEntity> findByIdAndFarmerUserId(Long id, Long userId);
    long countByFarmerId(Long farmerId);

    @Query("SELECT p.farmer.id, COUNT(p) FROM FarmPlotEntity p WHERE p.farmer.id IN :farmerIds GROUP BY p.farmer.id")
    List<Object[]> countGroupedByFarmerIds(@Param("farmerIds") Collection<Long> farmerIds);
}
