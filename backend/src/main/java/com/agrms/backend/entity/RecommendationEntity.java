package com.agrms.backend.entity;

import com.agrms.backend.entity.enums.RecommendationType;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "recommendations")
public class RecommendationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmer_id", nullable = false)
    private FarmerProfileEntity farmer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plot_id")
    private FarmPlotEntity plot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "crop_id")
    private CropEntity crop;

    @Enumerated(EnumType.STRING)
    @Column(name = "rec_type", nullable = false, length = 30)
    private RecommendationType recType;

    @Column(name = "input_snapshot_json", nullable = false, columnDefinition = "TEXT")
    private String inputSnapshotJson;

    @Column(name = "output_json", nullable = false, columnDefinition = "TEXT")
    private String outputJson;

    @Column(name = "summary_text", columnDefinition = "TEXT")
    private String summaryText;

    @Column(name = "model_version", nullable = false, length = 80)
    private String modelVersion;

    @Column(name = "is_fallback", nullable = false)
    private boolean fallback = false;

    @Column(name = "warnings_text", columnDefinition = "TEXT")
    private String warningsText;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public FarmerProfileEntity getFarmer() { return farmer; }
    public void setFarmer(FarmerProfileEntity farmer) { this.farmer = farmer; }
    public FarmPlotEntity getPlot() { return plot; }
    public void setPlot(FarmPlotEntity plot) { this.plot = plot; }
    public CropEntity getCrop() { return crop; }
    public void setCrop(CropEntity crop) { this.crop = crop; }
    public RecommendationType getRecType() { return recType; }
    public void setRecType(RecommendationType recType) { this.recType = recType; }
    public String getInputSnapshotJson() { return inputSnapshotJson; }
    public void setInputSnapshotJson(String inputSnapshotJson) { this.inputSnapshotJson = inputSnapshotJson; }
    public String getOutputJson() { return outputJson; }
    public void setOutputJson(String outputJson) { this.outputJson = outputJson; }
    public String getSummaryText() { return summaryText; }
    public void setSummaryText(String summaryText) { this.summaryText = summaryText; }
    public String getModelVersion() { return modelVersion; }
    public void setModelVersion(String modelVersion) { this.modelVersion = modelVersion; }
    public boolean isFallback() { return fallback; }
    public void setFallback(boolean fallback) { this.fallback = fallback; }
    public String getWarningsText() { return warningsText; }
    public void setWarningsText(String warningsText) { this.warningsText = warningsText; }
    public Instant getCreatedAt() { return createdAt; }
}
