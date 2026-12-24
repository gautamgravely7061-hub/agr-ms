package com.agrms.backend.repository;

import com.agrms.backend.entity.RecommendationEntity;
import com.agrms.backend.entity.enums.RecommendationType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RecommendationRepository extends JpaRepository<RecommendationEntity, Long> {
    Optional<RecommendationEntity> findTopByFarmerIdOrderByCreatedAtDesc(Long farmerId);
    Page<RecommendationEntity> findByFarmerIdOrderByCreatedAtDescIdDesc(Long farmerId, Pageable pageable);
    Page<RecommendationEntity> findByFarmerIdAndRecTypeOrderByCreatedAtDescIdDesc(
            Long farmerId, RecommendationType recType, Pageable pageable);
    long countByFarmerId(Long farmerId);
    long countByFallbackTrue();

    @Query("""
            SELECT COUNT(r),
                   COALESCE(SUM(CASE WHEN r.fallback = TRUE THEN 1 ELSE 0 END), 0)
            FROM RecommendationEntity r
            """)
    List<Object[]> summarizeTotalAndFallback();

    @Query("SELECT r.farmer.id, COUNT(r) FROM RecommendationEntity r WHERE r.farmer.id IN :farmerIds GROUP BY r.farmer.id")
    List<Object[]> countGroupedByFarmerIds(@Param("farmerIds") Collection<Long> farmerIds);

    @Query(
            value = """
            SELECT r FROM RecommendationEntity r
            JOIN FETCH r.farmer f
            JOIN FETCH f.user u
            LEFT JOIN FETCH r.plot p
            LEFT JOIN FETCH r.crop c
            WHERE (:recType IS NULL OR r.recType = :recType)
              AND (:fallbackOnly IS NULL OR r.fallback = :fallbackOnly)
            """,
            countQuery = """
            SELECT COUNT(r) FROM RecommendationEntity r
            WHERE (:recType IS NULL OR r.recType = :recType)
              AND (:fallbackOnly IS NULL OR r.fallback = :fallbackOnly)
            """)
    Page<RecommendationEntity> searchForAdmin(
            @Param("recType") RecommendationType recType,
            @Param("fallbackOnly") Boolean fallbackOnly,
            Pageable pageable);
}
