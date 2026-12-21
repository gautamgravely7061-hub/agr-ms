package com.agrms.backend.entity;

import com.agrms.backend.entity.enums.AlertSeverity;
import com.agrms.backend.entity.enums.WeatherAlertType;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "weather_alerts")
public class WeatherAlertEntity extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmer_id", nullable = false)
    private FarmerProfileEntity farmer;

    @Enumerated(EnumType.STRING)
    @Column(name = "alert_type", nullable = false, length = 30)
    private WeatherAlertType alertType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AlertSeverity severity;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "threshold_details", length = 255)
    private String thresholdDetails;

    @Column(name = "valid_from", nullable = false)
    private Instant validFrom;

    @Column(name = "valid_until")
    private Instant validUntil;

    @Column(name = "is_demo", nullable = false)
    private boolean demo = false;

    @Column(name = "acknowledged_at")
    private Instant acknowledgedAt;

    public Long getId() { return id; }
    public FarmerProfileEntity getFarmer() { return farmer; }
    public void setFarmer(FarmerProfileEntity farmer) { this.farmer = farmer; }
    public WeatherAlertType getAlertType() { return alertType; }
    public void setAlertType(WeatherAlertType alertType) { this.alertType = alertType; }
    public AlertSeverity getSeverity() { return severity; }
    public void setSeverity(AlertSeverity severity) { this.severity = severity; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getThresholdDetails() { return thresholdDetails; }
    public void setThresholdDetails(String thresholdDetails) { this.thresholdDetails = thresholdDetails; }
    public Instant getValidFrom() { return validFrom; }
    public void setValidFrom(Instant validFrom) { this.validFrom = validFrom; }
    public Instant getValidUntil() { return validUntil; }
    public void setValidUntil(Instant validUntil) { this.validUntil = validUntil; }
    public boolean isDemo() { return demo; }
    public void setDemo(boolean demo) { this.demo = demo; }
    public Instant getAcknowledgedAt() { return acknowledgedAt; }
    public void setAcknowledgedAt(Instant acknowledgedAt) { this.acknowledgedAt = acknowledgedAt; }
}
