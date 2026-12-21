package com.agrms.backend.entity;

import com.agrms.backend.entity.enums.IrrigationStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "irrigation_schedules")
public class IrrigationScheduleEntity extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "crop_id", nullable = false)
    private CropEntity crop;

    @Column(name = "scheduled_date", nullable = false)
    private LocalDate scheduledDate;

    @Column(name = "scheduled_time")
    private LocalTime scheduledTime;

    @Column(name = "water_amount_liters", precision = 10, scale = 2)
    private BigDecimal waterAmountLiters;

    @Column(name = "irrigation_method", length = 60)
    private String irrigationMethod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private IrrigationStatus status = IrrigationStatus.SCHEDULED;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(columnDefinition = "TEXT")
    private String notes;

    public Long getId() { return id; }
    public CropEntity getCrop() { return crop; }
    public void setCrop(CropEntity crop) { this.crop = crop; }
    public LocalDate getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(LocalDate scheduledDate) { this.scheduledDate = scheduledDate; }
    public LocalTime getScheduledTime() { return scheduledTime; }
    public void setScheduledTime(LocalTime scheduledTime) { this.scheduledTime = scheduledTime; }
    public BigDecimal getWaterAmountLiters() { return waterAmountLiters; }
    public void setWaterAmountLiters(BigDecimal waterAmountLiters) { this.waterAmountLiters = waterAmountLiters; }
    public String getIrrigationMethod() { return irrigationMethod; }
    public void setIrrigationMethod(String irrigationMethod) { this.irrigationMethod = irrigationMethod; }
    public IrrigationStatus getStatus() { return status; }
    public void setStatus(IrrigationStatus status) { this.status = status; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
