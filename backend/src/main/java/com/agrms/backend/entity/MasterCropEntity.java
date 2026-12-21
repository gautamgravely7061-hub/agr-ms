package com.agrms.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "master_crops")
public class MasterCropEntity extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "crop_name", nullable = false, unique = true, length = 120)
    private String cropName;

    @Column(name = "scientific_name", length = 150)
    private String scientificName;

    @Column(length = 60)
    private String category;

    @Column(name = "typical_season", length = 40)
    private String typicalSeason;

    @Column(name = "ideal_ph_min", precision = 4, scale = 2)
    private BigDecimal idealPhMin;

    @Column(name = "ideal_ph_max", precision = 4, scale = 2)
    private BigDecimal idealPhMax;

    @Column(name = "ideal_temp_min_c", precision = 5, scale = 2)
    private BigDecimal idealTempMinC;

    @Column(name = "ideal_temp_max_c", precision = 5, scale = 2)
    private BigDecimal idealTempMaxC;

    @Column(name = "water_requirement", length = 40)
    private String waterRequirement;

    @Column(name = "typical_duration_days")
    private Integer typicalDurationDays;

    @Column(name = "cultivation_guidelines", columnDefinition = "TEXT")
    private String cultivationGuidelines;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private UserEntity createdBy;

    public Long getId() { return id; }
    public String getCropName() { return cropName; }
    public void setCropName(String cropName) { this.cropName = cropName; }
    public String getScientificName() { return scientificName; }
    public void setScientificName(String scientificName) { this.scientificName = scientificName; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getTypicalSeason() { return typicalSeason; }
    public void setTypicalSeason(String typicalSeason) { this.typicalSeason = typicalSeason; }
    public BigDecimal getIdealPhMin() { return idealPhMin; }
    public void setIdealPhMin(BigDecimal idealPhMin) { this.idealPhMin = idealPhMin; }
    public BigDecimal getIdealPhMax() { return idealPhMax; }
    public void setIdealPhMax(BigDecimal idealPhMax) { this.idealPhMax = idealPhMax; }
    public BigDecimal getIdealTempMinC() { return idealTempMinC; }
    public void setIdealTempMinC(BigDecimal idealTempMinC) { this.idealTempMinC = idealTempMinC; }
    public BigDecimal getIdealTempMaxC() { return idealTempMaxC; }
    public void setIdealTempMaxC(BigDecimal idealTempMaxC) { this.idealTempMaxC = idealTempMaxC; }
    public String getWaterRequirement() { return waterRequirement; }
    public void setWaterRequirement(String waterRequirement) { this.waterRequirement = waterRequirement; }
    public Integer getTypicalDurationDays() { return typicalDurationDays; }
    public void setTypicalDurationDays(Integer typicalDurationDays) { this.typicalDurationDays = typicalDurationDays; }
    public String getCultivationGuidelines() { return cultivationGuidelines; }
    public void setCultivationGuidelines(String cultivationGuidelines) { this.cultivationGuidelines = cultivationGuidelines; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public UserEntity getCreatedBy() { return createdBy; }
    public void setCreatedBy(UserEntity createdBy) { this.createdBy = createdBy; }
}
