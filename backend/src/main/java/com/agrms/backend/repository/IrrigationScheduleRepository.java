package com.agrms.backend.repository;

import com.agrms.backend.entity.IrrigationScheduleEntity;
import com.agrms.backend.entity.enums.IrrigationStatus;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IrrigationScheduleRepository extends JpaRepository<IrrigationScheduleEntity, Long> {
    List<IrrigationScheduleEntity> findByCropIdOrderByScheduledDateAscIdAsc(Long cropId);
    List<IrrigationScheduleEntity> findByCropIdIn(Collection<Long> cropIds);
    Optional<IrrigationScheduleEntity> findByIdAndCropId(Long id, Long cropId);

    @Query("""
            SELECT i FROM IrrigationScheduleEntity i
            JOIN FETCH i.crop c
            JOIN FETCH c.plot p
            JOIN FETCH c.farmer f
            JOIN FETCH f.user u
            WHERE u.id = :userId
            ORDER BY i.scheduledDate DESC, i.id DESC
            """)
    List<IrrigationScheduleEntity> findAllByFarmerUserId(@Param("userId") Long userId);

    @Query("""
            SELECT i FROM IrrigationScheduleEntity i
            JOIN FETCH i.crop c
            JOIN FETCH c.farmer f
            JOIN FETCH f.user u
            WHERE i.status = :status
              AND i.scheduledDate BETWEEN :fromDate AND :toDate
            """)
    List<IrrigationScheduleEntity> findDueSchedules(
            @Param("status") IrrigationStatus status,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);
}
