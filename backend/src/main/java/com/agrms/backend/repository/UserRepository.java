package com.agrms.backend.repository;

import com.agrms.backend.entity.UserEntity;
import com.agrms.backend.entity.enums.AccountStatus;
import com.agrms.backend.entity.enums.UserRole;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    long countByRole(UserRole role);
    long countByRoleAndStatus(UserRole role, AccountStatus status);

    @Query("""
            SELECT u.status, COUNT(u)
            FROM UserEntity u
            WHERE u.role = :role
            GROUP BY u.status
            """)
    List<Object[]> countGroupedByStatusForRole(@Param("role") UserRole role);
}
