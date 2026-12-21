package com.agrms.backend;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class SchemaMigrationTest {

    @Autowired
    private EntityManager entityManager;

    @Test
    void flywayMigrationsAndHibernateValidationSucceed() {
        Number soilBenchmarkCount = (Number) entityManager
                .createNativeQuery("SELECT COUNT(*) FROM soil_reference_benchmarks")
                .getSingleResult();
        Number masterCropCount = (Number) entityManager
                .createNativeQuery("SELECT COUNT(*) FROM master_crops")
                .getSingleResult();
        Number diseaseRefCount = (Number) entityManager
                .createNativeQuery("SELECT COUNT(*) FROM disease_pest_reference")
                .getSingleResult();
        Number demoCropCount = (Number) entityManager
                .createNativeQuery("SELECT COUNT(*) FROM crops")
                .getSingleResult();
        Number demoWeatherCount = (Number) entityManager
                .createNativeQuery("SELECT COUNT(*) FROM weather_snapshots")
                .getSingleResult();
        Number demoRecCount = (Number) entityManager
                .createNativeQuery("SELECT COUNT(*) FROM recommendations")
                .getSingleResult();

        assertThat(soilBenchmarkCount.longValue()).isEqualTo(5L);
        assertThat(masterCropCount.longValue()).isEqualTo(5L);
        assertThat(diseaseRefCount.longValue()).isEqualTo(4L);
        assertThat(demoCropCount.longValue()).isEqualTo(1L);
        assertThat(demoWeatherCount.longValue()).isEqualTo(1L);
        assertThat(demoRecCount.longValue()).isEqualTo(1L);
    }
}
