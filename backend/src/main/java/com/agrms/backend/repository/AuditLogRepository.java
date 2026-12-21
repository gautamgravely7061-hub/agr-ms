package com.agrms.backend.repository;

import com.agrms.backend.entity.AuditLogEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AuditLogRepository extends JpaRepository<AuditLogEntity, Long> {
    @Query(
            value = "SELECT a FROM AuditLogEntity a LEFT JOIN FETCH a.actorUser ORDER BY a.createdAt DESC, a.id DESC",
            countQuery = "SELECT COUNT(a) FROM AuditLogEntity a")
    Page<AuditLogEntity> findAllWithActorOrderByCreatedAtDesc(Pageable pageable);
}
