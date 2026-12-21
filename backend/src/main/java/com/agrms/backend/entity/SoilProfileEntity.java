package com.agrms.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "soil_profiles")
public class SoilProfileEntity extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plot_id", nullable = false, unique = true)
    private FarmPlotEntity plot;

    @Column(name = "soil_type", nullable = false, length = 50)
    private String soilType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "soil_reference_id")
    private SoilReferenceBenchmarkEntity soilReference;

    @Column(name = "baseline_moisture_pct", precision = 5, scale = 2)
    private BigDecimal baselineMoisturePct;

    @Column(columnDefinition = "TEXT")
    private String notes;

    public Long getId() { return id; }
    public FarmPlotEntity getPlot() { return plot; }
    public void setPlot(FarmPlotEntity plot) { this.plot = plot; }
    public String getSoilType() { return soilType; }
    public void setSoilType(String soilType) { this.soilType = soilType; }
    public SoilReferenceBenchmarkEntity getSoilReference() { return soilReference; }
    public void setSoilReference(SoilReferenceBenchmarkEntity soilReference) { this.soilReference = soilReference; }
    public BigDecimal getBaselineMoisturePct() { return baselineMoisturePct; }
    public void setBaselineMoisturePct(BigDecimal baselineMoisturePct) { this.baselineMoisturePct = baselineMoisturePct; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
