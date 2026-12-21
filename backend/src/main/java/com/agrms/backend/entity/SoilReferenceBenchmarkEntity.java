package com.agrms.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "soil_reference_benchmarks")
public class SoilReferenceBenchmarkEntity extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "soil_type", nullable = false, unique = true, length = 50)
    private String soilType;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "water_retention_class", length = 40)
    private String waterRetentionClass;

    @Column(name = "ideal_ph_min", precision = 4, scale = 2)
    private BigDecimal idealPhMin;

    @Column(name = "ideal_ph_max", precision = 4, scale = 2)
    private BigDecimal idealPhMax;

    @Column(name = "ideal_n_min", precision = 8, scale = 2)
    private BigDecimal idealNMin;

    @Column(name = "ideal_n_max", precision = 8, scale = 2)
    private BigDecimal idealNMax;

    @Column(name = "ideal_p_min", precision = 8, scale = 2)
    private BigDecimal idealPMin;

    @Column(name = "ideal_p_max", precision = 8, scale = 2)
    private BigDecimal idealPMax;

    @Column(name = "ideal_k_min", precision = 8, scale = 2)
    private BigDecimal idealKMin;

    @Column(name = "ideal_k_max", precision = 8, scale = 2)
    private BigDecimal idealKMax;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private UserEntity createdBy;

    public Long getId() { return id; }
    public String getSoilType() { return soilType; }
    public void setSoilType(String soilType) { this.soilType = soilType; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getWaterRetentionClass() { return waterRetentionClass; }
    public void setWaterRetentionClass(String waterRetentionClass) { this.waterRetentionClass = waterRetentionClass; }
    public BigDecimal getIdealPhMin() { return idealPhMin; }
    public void setIdealPhMin(BigDecimal idealPhMin) { this.idealPhMin = idealPhMin; }
    public BigDecimal getIdealPhMax() { return idealPhMax; }
    public void setIdealPhMax(BigDecimal idealPhMax) { this.idealPhMax = idealPhMax; }
    public BigDecimal getIdealNMin() { return idealNMin; }
    public void setIdealNMin(BigDecimal idealNMin) { this.idealNMin = idealNMin; }
    public BigDecimal getIdealNMax() { return idealNMax; }
    public void setIdealNMax(BigDecimal idealNMax) { this.idealNMax = idealNMax; }
    public BigDecimal getIdealPMin() { return idealPMin; }
    public void setIdealPMin(BigDecimal idealPMin) { this.idealPMin = idealPMin; }
    public BigDecimal getIdealPMax() { return idealPMax; }
    public void setIdealPMax(BigDecimal idealPMax) { this.idealPMax = idealPMax; }
    public BigDecimal getIdealKMin() { return idealKMin; }
    public void setIdealKMin(BigDecimal idealKMin) { this.idealKMin = idealKMin; }
    public BigDecimal getIdealKMax() { return idealKMax; }
    public void setIdealKMax(BigDecimal idealKMax) { this.idealKMax = idealKMax; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public UserEntity getCreatedBy() { return createdBy; }
    public void setCreatedBy(UserEntity createdBy) { this.createdBy = createdBy; }
}
