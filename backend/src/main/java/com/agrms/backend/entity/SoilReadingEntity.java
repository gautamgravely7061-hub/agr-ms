package com.agrms.backend.entity;

import com.agrms.backend.entity.enums.SoilReadingSource;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "soil_readings")
public class SoilReadingEntity extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "soil_profile_id", nullable = false)
    private SoilProfileEntity soilProfile;

    @Column(precision = 4, scale = 2)
    private BigDecimal ph;

    @Column(name = "nitrogen_kg_ha", precision = 8, scale = 2)
    private BigDecimal nitrogenKgHa;

    @Column(name = "phosphorus_kg_ha", precision = 8, scale = 2)
    private BigDecimal phosphorusKgHa;

    @Column(name = "potassium_kg_ha", precision = 8, scale = 2)
    private BigDecimal potassiumKgHa;

    @Column(name = "moisture_pct", precision = 5, scale = 2)
    private BigDecimal moisturePct;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SoilReadingSource source = SoilReadingSource.MANUAL;

    @Column(name = "lab_reference", length = 120)
    private String labReference;

    @Column(name = "measured_at", nullable = false)
    private Instant measuredAt;

    @Column(columnDefinition = "TEXT")
    private String notes;

    public Long getId() { return id; }
    public SoilProfileEntity getSoilProfile() { return soilProfile; }
    public void setSoilProfile(SoilProfileEntity soilProfile) { this.soilProfile = soilProfile; }
    public BigDecimal getPh() { return ph; }
    public void setPh(BigDecimal ph) { this.ph = ph; }
    public BigDecimal getNitrogenKgHa() { return nitrogenKgHa; }
    public void setNitrogenKgHa(BigDecimal nitrogenKgHa) { this.nitrogenKgHa = nitrogenKgHa; }
    public BigDecimal getPhosphorusKgHa() { return phosphorusKgHa; }
    public void setPhosphorusKgHa(BigDecimal phosphorusKgHa) { this.phosphorusKgHa = phosphorusKgHa; }
    public BigDecimal getPotassiumKgHa() { return potassiumKgHa; }
    public void setPotassiumKgHa(BigDecimal potassiumKgHa) { this.potassiumKgHa = potassiumKgHa; }
    public BigDecimal getMoisturePct() { return moisturePct; }
    public void setMoisturePct(BigDecimal moisturePct) { this.moisturePct = moisturePct; }
    public SoilReadingSource getSource() { return source; }
    public void setSource(SoilReadingSource source) { this.source = source; }
    public String getLabReference() { return labReference; }
    public void setLabReference(String labReference) { this.labReference = labReference; }
    public Instant getMeasuredAt() { return measuredAt; }
    public void setMeasuredAt(Instant measuredAt) { this.measuredAt = measuredAt; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
