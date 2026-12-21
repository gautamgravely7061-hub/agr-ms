package com.agrms.backend.entity;

import com.agrms.backend.entity.enums.AreaUnit;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "farm_plots")
public class FarmPlotEntity extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmer_id", nullable = false)
    private FarmerProfileEntity farmer;

    @Column(name = "plot_name", nullable = false, length = 120)
    private String plotName;

    @Column(name = "area_value", nullable = false, precision = 10, scale = 2)
    private BigDecimal areaValue;

    @Enumerated(EnumType.STRING)
    @Column(name = "area_unit", nullable = false, length = 20)
    private AreaUnit areaUnit = AreaUnit.ACRE;

    @Column(precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "irrigation_source", length = 60)
    private String irrigationSource;

    @Column(columnDefinition = "TEXT")
    private String notes;

    public Long getId() { return id; }
    public FarmerProfileEntity getFarmer() { return farmer; }
    public void setFarmer(FarmerProfileEntity farmer) { this.farmer = farmer; }
    public String getPlotName() { return plotName; }
    public void setPlotName(String plotName) { this.plotName = plotName; }
    public BigDecimal getAreaValue() { return areaValue; }
    public void setAreaValue(BigDecimal areaValue) { this.areaValue = areaValue; }
    public AreaUnit getAreaUnit() { return areaUnit; }
    public void setAreaUnit(AreaUnit areaUnit) { this.areaUnit = areaUnit; }
    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
    public String getIrrigationSource() { return irrigationSource; }
    public void setIrrigationSource(String irrigationSource) { this.irrigationSource = irrigationSource; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
