package com.agrms.backend.repository;

import com.agrms.backend.entity.CropEntity;
import com.agrms.backend.entity.enums.CropStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CropRepository extends JpaRepository<CropEntity, Long> {
    long countByFarmerId(Long farmerId);
    long countByFarmerIdAndStatus(Long farmerId, CropStatus status);
    List<CropEntity> findTop5ByFarmerIdOrderByCreatedAtDesc(Long farmerId);
    boolean existsByPlotId(Long plotId);
    Optional<CropEntity> findByIdAndFarmerUserId(Long id, Long userId);

    @Query("""
            SELECT c FROM CropEntity c
            JOIN FETCH c.plot p
            WHERE c.farmer.id = :farmerId
            ORDER BY c.createdAt DESC, c.id DESC
            """)
    List<CropEntity> findRecentByFarmerIdWithPlot(@Param("farmerId") Long farmerId, Pageable pageable);

    @Query("""
            SELECT COUNT(c),
                   COALESCE(SUM(CASE WHEN c.status = com.agrms.backend.entity.enums.CropStatus.ACTIVE THEN 1 ELSE 0 END), 0)
            FROM CropEntity c
            WHERE c.farmer.id = :farmerId
            """)
    List<Object[]> summarizeCountsByFarmerId(@Param("farmerId") Long farmerId);

    @Query("""
            SELECT c.farmer.id, COUNT(c),
                   COALESCE(SUM(CASE WHEN c.status = com.agrms.backend.entity.enums.CropStatus.ACTIVE THEN 1 ELSE 0 END), 0)
            FROM CropEntity c
            WHERE c.farmer.id IN :farmerIds
            GROUP BY c.farmer.id
            """)
    List<Object[]> countTotalAndActiveByFarmerIds(@Param("farmerIds") Collection<Long> farmerIds);

    @Query("""
            SELECT c FROM CropEntity c
            JOIN FETCH c.farmer f
            JOIN FETCH f.user u
            JOIN FETCH c.plot p
            WHERE c.status = com.agrms.backend.entity.enums.CropStatus.ACTIVE
            """)
    List<CropEntity> findAllActiveWithFarmerAndUser();

    @Query("""
            SELECT c FROM CropEntity c
            JOIN FETCH c.plot p
            WHERE c.farmer.user.id = :userId
              AND (:status IS NULL OR c.status = :status)
              AND (:plotId IS NULL OR p.id = :plotId)
              AND (:fromDate IS NULL OR c.plantingDate >= :fromDate)
              AND (:toDate IS NULL OR c.plantingDate <= :toDate)
            ORDER BY c.plantingDate DESC, c.id DESC
            """)
    List<CropEntity> findForReport(
            @Param("userId") Long userId,
            @Param("status") CropStatus status,
            @Param("plotId") Long plotId,
            @Param("fromDate") java.time.LocalDate fromDate,
            @Param("toDate") java.time.LocalDate toDate);

    @Query(
            value = """
            SELECT c FROM CropEntity c
            JOIN FETCH c.plot p
            WHERE c.farmer.user.id = :userId
              AND (:status IS NULL OR c.status = :status)
              AND (:plotId IS NULL OR p.id = :plotId)
              AND (:search IS NULL OR LOWER(c.cropName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(c.variety, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """,
            countQuery = """
            SELECT COUNT(c) FROM CropEntity c
            WHERE c.farmer.user.id = :userId
              AND (:status IS NULL OR c.status = :status)
              AND (:plotId IS NULL OR c.plot.id = :plotId)
              AND (:search IS NULL OR LOWER(c.cropName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(c.variety, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<CropEntity> searchFarmerCrops(
            @Param("userId") Long userId,
            @Param("status") CropStatus status,
            @Param("plotId") Long plotId,
            @Param("search") String search,
            Pageable pageable);
}
