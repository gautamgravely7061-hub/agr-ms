package com.agrms.backend.entity;

import com.agrms.backend.entity.enums.AreaUnit;
import com.agrms.backend.entity.enums.CropStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "crops")
public class CropEntity extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmer_id", nullable = false)
    private FarmerProfileEntity farmer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plot_id", nullable = false)
    private FarmPlotEntity plot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "master_crop_id")
    private MasterCropEntity masterCrop;

    @Column(name = "crop_name", nullable = false, length = 120)
    private String cropName;

    @Column(length = 120)
    private String variety;

    @Column(name = "planted_area_value", nullable = false, precision = 10, scale = 2)
    private BigDecimal plantedAreaValue;

    @Enumerated(EnumType.STRING)
    @Column(name = "planted_area_unit", nullable = false, length = 20)
    private AreaUnit plantedAreaUnit = AreaUnit.ACRE;

    @Column(name = "planting_date", nullable = false)
    private LocalDate plantingDate;

    @Column(name = "expected_harvest_date")
    private LocalDate expectedHarvestDate;

    @Column(name = "actual_harvest_date")
    private LocalDate actualHarvestDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CropStatus status = CropStatus.ACTIVE;

    @Column(name = "growth_stage", length = 60)
    private String growthStage;

    @Column(columnDefinition = "TEXT")
    private String notes;

    public Long getId() { return id; }
    public FarmerProfileEntity getFarmer() { return farmer; }
    public void setFarmer(FarmerProfileEntity farmer) { this.farmer = farmer; }
    public FarmPlotEntity getPlot() { return plot; }
    public void setPlot(FarmPlotEntity plot) { this.plot = plot; }
    public MasterCropEntity getMasterCrop() { return masterCrop; }
    public void setMasterCrop(MasterCropEntity masterCrop) { this.masterCrop = masterCrop; }
    public String getCropName() { return cropName; }
    public void setCropName(String cropName) { this.cropName = cropName; }
    public String getVariety() { return variety; }
    public void setVariety(String variety) { this.variety = variety; }
    public BigDecimal getPlantedAreaValue() { return plantedAreaValue; }
    public void setPlantedAreaValue(BigDecimal plantedAreaValue) { this.plantedAreaValue = plantedAreaValue; }
    public AreaUnit getPlantedAreaUnit() { return plantedAreaUnit; }
    public void setPlantedAreaUnit(AreaUnit plantedAreaUnit) { this.plantedAreaUnit = plantedAreaUnit; }
    public LocalDate getPlantingDate() { return plantingDate; }
    public void setPlantingDate(LocalDate plantingDate) { this.plantingDate = plantingDate; }
    public LocalDate getExpectedHarvestDate() { return expectedHarvestDate; }
    public void setExpectedHarvestDate(LocalDate expectedHarvestDate) { this.expectedHarvestDate = expectedHarvestDate; }
    public LocalDate getActualHarvestDate() { return actualHarvestDate; }
    public void setActualHarvestDate(LocalDate actualHarvestDate) { this.actualHarvestDate = actualHarvestDate; }
    public CropStatus getStatus() { return status; }
    public void setStatus(CropStatus status) { this.status = status; }
    public String getGrowthStage() { return growthStage; }
    public void setGrowthStage(String growthStage) { this.growthStage = growthStage; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
