package com.agrms.backend.repository;

import com.agrms.backend.entity.NotificationEntity;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<NotificationEntity, Long> {
    long countByUserIdAndReadFalse(Long userId);
    boolean existsByDedupeKey(String dedupeKey);
    Page<NotificationEntity> findByUserIdOrderByCreatedAtDescIdDesc(Long userId, Pageable pageable);
    Page<NotificationEntity> findByUserIdAndReadOrderByCreatedAtDescIdDesc(Long userId, boolean read, Pageable pageable);
    Optional<NotificationEntity> findByIdAndUserId(Long id, Long userId);

    @Modifying
    @Query("UPDATE NotificationEntity n SET n.read = TRUE, n.readAt = :now WHERE n.user.id = :userId AND n.read = FALSE")
    int markAllAsReadByUserId(@Param("userId") Long userId, @Param("now") Instant now);
}
