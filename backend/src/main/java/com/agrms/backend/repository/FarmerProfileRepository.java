package com.agrms.backend.repository;

import com.agrms.backend.entity.FarmerProfileEntity;
import com.agrms.backend.entity.enums.AccountStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FarmerProfileRepository extends JpaRepository<FarmerProfileEntity, Long> {
    Optional<FarmerProfileEntity> findByUserId(Long userId);
    boolean existsByPhone(String phone);

    @Query("SELECT fp.fullName FROM FarmerProfileEntity fp WHERE fp.user.id = :userId")
    Optional<String> findFullNameByUserId(@Param("userId") Long userId);

    @Query(
            value = """
            SELECT fp FROM FarmerProfileEntity fp
            JOIN FETCH fp.user u
            WHERE u.role = com.agrms.backend.entity.enums.UserRole.FARMER
              AND (:status IS NULL OR u.status = :status)
              AND (:search IS NULL OR LOWER(fp.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(fp.district, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(fp.state, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """,
            countQuery = """
            SELECT COUNT(fp) FROM FarmerProfileEntity fp
            JOIN fp.user u
            WHERE u.role = com.agrms.backend.entity.enums.UserRole.FARMER
              AND (:status IS NULL OR u.status = :status)
              AND (:search IS NULL OR LOWER(fp.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(fp.district, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(fp.state, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<FarmerProfileEntity> searchFarmers(
            @Param("status") AccountStatus status,
            @Param("search") String search,
            Pageable pageable);
}
