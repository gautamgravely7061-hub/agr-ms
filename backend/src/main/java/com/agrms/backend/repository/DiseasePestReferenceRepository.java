package com.agrms.backend.repository;

import com.agrms.backend.entity.DiseasePestReferenceEntity;
import com.agrms.backend.entity.enums.DiseasePestEntryType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DiseasePestReferenceRepository extends JpaRepository<DiseasePestReferenceEntity, Long> {
    List<DiseasePestReferenceEntity> findAllByOrderByEntryTypeAscNameAsc();

    @Query("""
            SELECT d FROM DiseasePestReferenceEntity d
            WHERE d.active = TRUE
              AND (:entryType IS NULL OR d.entryType = :entryType)
              AND (:search IS NULL OR LOWER(d.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(d.affectedCrops, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(d.symptoms, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY d.entryType ASC, d.name ASC
            """)
    List<DiseasePestReferenceEntity> searchActive(
            @Param("entryType") DiseasePestEntryType entryType,
            @Param("search") String search);
}
