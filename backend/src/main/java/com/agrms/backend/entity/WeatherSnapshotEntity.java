package com.agrms.backend.entity;

import com.agrms.backend.entity.enums.SnapshotType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "weather_snapshots")
public class WeatherSnapshotEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "farmer_id")
    private FarmerProfileEntity farmer;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "provider_name", nullable = false, length = 60)
    private String providerName;

    @Enumerated(EnumType.STRING)
    @Column(name = "snapshot_type", nullable = false, length = 20)
    private SnapshotType snapshotType;

    @Column(name = "forecast_date")
    private LocalDate forecastDate;

    @Column(name = "temp_current_c", precision = 5, scale = 2)
    private BigDecimal tempCurrentC;

    @Column(name = "temp_min_c", precision = 5, scale = 2)
    private BigDecimal tempMinC;

    @Column(name = "temp_max_c", precision = 5, scale = 2)
    private BigDecimal tempMaxC;

    @Column(name = "humidity_pct", precision = 5, scale = 2)
    private BigDecimal humidityPct;

    @Column(name = "rainfall_mm", precision = 7, scale = 2)
    private BigDecimal rainfallMm;

    @Column(name = "wind_speed_kmh", precision = 6, scale = 2)
    private BigDecimal windSpeedKmh;

    @Column(name = "condition_summary", length = 150)
    private String conditionSummary;

    @Column(name = "raw_payload_json", columnDefinition = "TEXT")
    private String rawPayloadJson;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public FarmerProfileEntity getFarmer() { return farmer; }
    public void setFarmer(FarmerProfileEntity farmer) { this.farmer = farmer; }
    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
    public String getProviderName() { return providerName; }
    public void setProviderName(String providerName) { this.providerName = providerName; }
    public SnapshotType getSnapshotType() { return snapshotType; }
    public void setSnapshotType(SnapshotType snapshotType) { this.snapshotType = snapshotType; }
    public LocalDate getForecastDate() { return forecastDate; }
    public void setForecastDate(LocalDate forecastDate) { this.forecastDate = forecastDate; }
    public BigDecimal getTempCurrentC() { return tempCurrentC; }
    public void setTempCurrentC(BigDecimal tempCurrentC) { this.tempCurrentC = tempCurrentC; }
    public BigDecimal getTempMinC() { return tempMinC; }
    public void setTempMinC(BigDecimal tempMinC) { this.tempMinC = tempMinC; }
    public BigDecimal getTempMaxC() { return tempMaxC; }
    public void setTempMaxC(BigDecimal tempMaxC) { this.tempMaxC = tempMaxC; }
    public BigDecimal getHumidityPct() { return humidityPct; }
    public void setHumidityPct(BigDecimal humidityPct) { this.humidityPct = humidityPct; }
    public BigDecimal getRainfallMm() { return rainfallMm; }
    public void setRainfallMm(BigDecimal rainfallMm) { this.rainfallMm = rainfallMm; }
    public BigDecimal getWindSpeedKmh() { return windSpeedKmh; }
    public void setWindSpeedKmh(BigDecimal windSpeedKmh) { this.windSpeedKmh = windSpeedKmh; }
    public String getConditionSummary() { return conditionSummary; }
    public void setConditionSummary(String conditionSummary) { this.conditionSummary = conditionSummary; }
    public String getRawPayloadJson() { return rawPayloadJson; }
    public void setRawPayloadJson(String rawPayloadJson) { this.rawPayloadJson = rawPayloadJson; }
    public Instant getFetchedAt() { return fetchedAt; }
    public void setFetchedAt(Instant fetchedAt) { this.fetchedAt = fetchedAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public Instant getCreatedAt() { return createdAt; }
}
