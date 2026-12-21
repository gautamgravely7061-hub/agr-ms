package com.agrms.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "fertilizer_logs")
public class FertilizerLogEntity extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "crop_id", nullable = false)
    private CropEntity crop;

    @Column(name = "fertilizer_name", nullable = false, length = 120)
    private String fertilizerName;

    @Column(name = "npk_ratio", length = 30)
    private String npkRatio;

    @Column(name = "quantity_value", nullable = false, precision = 10, scale = 2)
    private BigDecimal quantityValue;

    @Column(name = "quantity_unit", nullable = false, length = 20)
    private String quantityUnit = "KG";

    @Column(name = "application_method", length = 60)
    private String applicationMethod;

    @Column(name = "applied_at", nullable = false)
    private LocalDate appliedAt;

    @Column(columnDefinition = "TEXT")
    private String notes;

    public Long getId() { return id; }
    public CropEntity getCrop() { return crop; }
    public void setCrop(CropEntity crop) { this.crop = crop; }
    public String getFertilizerName() { return fertilizerName; }
    public void setFertilizerName(String fertilizerName) { this.fertilizerName = fertilizerName; }
    public String getNpkRatio() { return npkRatio; }
    public void setNpkRatio(String npkRatio) { this.npkRatio = npkRatio; }
    public BigDecimal getQuantityValue() { return quantityValue; }
    public void setQuantityValue(BigDecimal quantityValue) { this.quantityValue = quantityValue; }
    public String getQuantityUnit() { return quantityUnit; }
    public void setQuantityUnit(String quantityUnit) { this.quantityUnit = quantityUnit; }
    public String getApplicationMethod() { return applicationMethod; }
    public void setApplicationMethod(String applicationMethod) { this.applicationMethod = applicationMethod; }
    public LocalDate getAppliedAt() { return appliedAt; }
    public void setAppliedAt(LocalDate appliedAt) { this.appliedAt = appliedAt; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
