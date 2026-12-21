package com.agrms.backend.entity;

import com.agrms.backend.entity.enums.HealthStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "crop_monitoring_logs")
public class CropMonitoringLogEntity extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "crop_id", nullable = false)
    private CropEntity crop;

    @Column(name = "growth_stage", length = 60)
    private String growthStage;

    @Enumerated(EnumType.STRING)
    @Column(name = "health_status", nullable = false, length = 30)
    private HealthStatus healthStatus = HealthStatus.HEALTHY;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "disease_ref_id")
    private DiseasePestReferenceEntity diseaseRef;

    @Column(name = "disease_observed", length = 150)
    private String diseaseObserved;

    @Column(name = "pest_observed", length = 150)
    private String pestObserved;

    @Column(name = "soil_moisture_pct", precision = 5, scale = 2)
    private BigDecimal soilMoisturePct;

    @Column(name = "action_taken", columnDefinition = "TEXT")
    private String actionTaken;

    @Column(name = "observed_at", nullable = false)
    private Instant observedAt;

    @Column(columnDefinition = "TEXT")
    private String notes;

    public Long getId() { return id; }
    public CropEntity getCrop() { return crop; }
    public void setCrop(CropEntity crop) { this.crop = crop; }
    public String getGrowthStage() { return growthStage; }
    public void setGrowthStage(String growthStage) { this.growthStage = growthStage; }
    public HealthStatus getHealthStatus() { return healthStatus; }
    public void setHealthStatus(HealthStatus healthStatus) { this.healthStatus = healthStatus; }
    public DiseasePestReferenceEntity getDiseaseRef() { return diseaseRef; }
    public void setDiseaseRef(DiseasePestReferenceEntity diseaseRef) { this.diseaseRef = diseaseRef; }
    public String getDiseaseObserved() { return diseaseObserved; }
    public void setDiseaseObserved(String diseaseObserved) { this.diseaseObserved = diseaseObserved; }
    public String getPestObserved() { return pestObserved; }
    public void setPestObserved(String pestObserved) { this.pestObserved = pestObserved; }
    public BigDecimal getSoilMoisturePct() { return soilMoisturePct; }
    public void setSoilMoisturePct(BigDecimal soilMoisturePct) { this.soilMoisturePct = soilMoisturePct; }
    public String getActionTaken() { return actionTaken; }
    public void setActionTaken(String actionTaken) { this.actionTaken = actionTaken; }
    public Instant getObservedAt() { return observedAt; }
    public void setObservedAt(Instant observedAt) { this.observedAt = observedAt; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
