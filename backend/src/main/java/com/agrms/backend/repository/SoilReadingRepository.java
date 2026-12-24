package com.agrms.backend.repository;

import com.agrms.backend.entity.SoilReadingEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SoilReadingRepository extends JpaRepository<SoilReadingEntity, Long> {
    Optional<SoilReadingEntity> findTopBySoilProfilePlotFarmerIdOrderByMeasuredAtDesc(Long farmerId);

    @Query("""
            SELECT sr FROM SoilReadingEntity sr
            JOIN FETCH sr.soilProfile sp
            JOIN FETCH sp.plot p
            WHERE p.farmer.id = :farmerId
            ORDER BY sr.measuredAt DESC, sr.id DESC
            """)
    List<SoilReadingEntity> findLatestByFarmerIdWithPlot(@Param("farmerId") Long farmerId, Pageable pageable);

    List<SoilReadingEntity> findBySoilProfileIdOrderByMeasuredAtDescIdDesc(Long soilProfileId);
    Optional<SoilReadingEntity> findByIdAndSoilProfilePlotIdAndSoilProfilePlotFarmerUserId(
            Long id, Long plotId, Long userId);
}
