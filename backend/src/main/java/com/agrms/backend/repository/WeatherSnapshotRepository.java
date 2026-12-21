package com.agrms.backend.repository;

import com.agrms.backend.entity.WeatherSnapshotEntity;
import com.agrms.backend.entity.enums.SnapshotType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WeatherSnapshotRepository extends JpaRepository<WeatherSnapshotEntity, Long> {
    Optional<WeatherSnapshotEntity> findTopByFarmerIdOrderByFetchedAtDesc(Long farmerId);

    Optional<WeatherSnapshotEntity> findTopByFarmerIdAndSnapshotTypeAndExpiresAtAfterOrderByFetchedAtDesc(
            Long farmerId, SnapshotType snapshotType, Instant now);

    Optional<WeatherSnapshotEntity> findTopByFarmerIdAndSnapshotTypeOrderByFetchedAtDesc(
            Long farmerId, SnapshotType snapshotType);

    List<WeatherSnapshotEntity> findByFarmerIdAndSnapshotTypeAndExpiresAtAfterOrderByForecastDateAsc(
            Long farmerId, SnapshotType snapshotType, Instant now);

    List<WeatherSnapshotEntity> findTop7ByFarmerIdAndSnapshotTypeOrderByForecastDateAsc(
            Long farmerId, SnapshotType snapshotType);

    List<WeatherSnapshotEntity> findTop10ByFarmerIdAndSnapshotTypeInOrderByFetchedAtDesc(
            Long farmerId, List<SnapshotType> types);

    void deleteByFarmerIdAndSnapshotType(Long farmerId, SnapshotType snapshotType);
}
