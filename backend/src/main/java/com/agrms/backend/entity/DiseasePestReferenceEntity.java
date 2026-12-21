package com.agrms.backend.entity;

import com.agrms.backend.entity.enums.DiseasePestEntryType;
import jakarta.persistence.*;

@Entity
@Table(name = "disease_pest_reference")
public class DiseasePestReferenceEntity extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false, length = 20)
    private DiseasePestEntryType entryType;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "affected_crops", length = 255)
    private String affectedCrops;

    @Column(columnDefinition = "TEXT")
    private String symptoms;

    @Column(name = "preventive_measures", columnDefinition = "TEXT")
    private String preventiveMeasures;

    @Column(name = "corrective_measures", columnDefinition = "TEXT")
    private String correctiveMeasures;

    @Column(name = "severity_level", length = 20)
    private String severityLevel;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private UserEntity createdBy;

    public Long getId() { return id; }
    public DiseasePestEntryType getEntryType() { return entryType; }
    public void setEntryType(DiseasePestEntryType entryType) { this.entryType = entryType; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAffectedCrops() { return affectedCrops; }
    public void setAffectedCrops(String affectedCrops) { this.affectedCrops = affectedCrops; }
    public String getSymptoms() { return symptoms; }
    public void setSymptoms(String symptoms) { this.symptoms = symptoms; }
    public String getPreventiveMeasures() { return preventiveMeasures; }
    public void setPreventiveMeasures(String preventiveMeasures) { this.preventiveMeasures = preventiveMeasures; }
    public String getCorrectiveMeasures() { return correctiveMeasures; }
    public void setCorrectiveMeasures(String correctiveMeasures) { this.correctiveMeasures = correctiveMeasures; }
    public String getSeverityLevel() { return severityLevel; }
    public void setSeverityLevel(String severityLevel) { this.severityLevel = severityLevel; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public UserEntity getCreatedBy() { return createdBy; }
    public void setCreatedBy(UserEntity createdBy) { this.createdBy = createdBy; }
}
