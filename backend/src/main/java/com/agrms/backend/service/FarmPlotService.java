package com.agrms.backend.service;

import com.agrms.backend.dto.plot.FarmPlotRequest;
import com.agrms.backend.dto.plot.FarmPlotResponse;
import com.agrms.backend.entity.FarmPlotEntity;
import com.agrms.backend.entity.FarmerProfileEntity;
import com.agrms.backend.exception.ResourceNotFoundException;
import com.agrms.backend.repository.CropRepository;
import com.agrms.backend.repository.FarmPlotRepository;
import com.agrms.backend.repository.FarmerProfileRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FarmPlotService {

    private final FarmPlotRepository farmPlotRepository;
    private final FarmerProfileRepository farmerProfileRepository;
    private final CropRepository cropRepository;

    public FarmPlotService(
            FarmPlotRepository farmPlotRepository,
            FarmerProfileRepository farmerProfileRepository,
            CropRepository cropRepository) {
        this.farmPlotRepository = farmPlotRepository;
        this.farmerProfileRepository = farmerProfileRepository;
        this.cropRepository = cropRepository;
    }

    @Transactional(readOnly = true)
    public List<FarmPlotResponse> listMyPlots(Long userId) {
        FarmerProfileEntity farmer = requireFarmer(userId);
        return farmPlotRepository.findByFarmerIdOrderByCreatedAtDesc(farmer.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public FarmPlotResponse createPlot(Long userId, FarmPlotRequest request) {
        FarmerProfileEntity farmer = requireFarmer(userId);
        FarmPlotEntity plot = new FarmPlotEntity();
        plot.setFarmer(farmer);
        applyFields(plot, request);
        return toResponse(farmPlotRepository.save(plot));
    }

    @Transactional
    public FarmPlotResponse updatePlot(Long userId, Long plotId, FarmPlotRequest request) {
        FarmPlotEntity plot = farmPlotRepository.findByIdAndFarmerUserId(plotId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Farm plot not found."));
        applyFields(plot, request);
        return toResponse(farmPlotRepository.save(plot));
    }

    @Transactional
    public void deletePlot(Long userId, Long plotId) {
        FarmPlotEntity plot = farmPlotRepository.findByIdAndFarmerUserId(plotId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Farm plot not found."));
        if (cropRepository.existsByPlotId(plot.getId())) {
            throw new IllegalStateException(
                    "Cannot delete a plot that has existing crop records. Delete or move its crops first.");
        }
        farmPlotRepository.delete(plot);
    }

    private FarmerProfileEntity requireFarmer(Long userId) {
        return farmerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer profile not found."));
    }

    private void applyFields(FarmPlotEntity plot, FarmPlotRequest request) {
        plot.setPlotName(request.plotName().trim());
        plot.setAreaValue(request.areaValue());
        plot.setAreaUnit(request.areaUnit());
        plot.setLatitude(request.latitude());
        plot.setLongitude(request.longitude());
        plot.setIrrigationSource(trimToNull(request.irrigationSource()));
        plot.setNotes(trimToNull(request.notes()));
    }

    private FarmPlotResponse toResponse(FarmPlotEntity plot) {
        return new FarmPlotResponse(
                plot.getId(),
                plot.getPlotName(),
                plot.getAreaValue(),
                plot.getAreaUnit(),
                plot.getLatitude(),
                plot.getLongitude(),
                plot.getIrrigationSource(),
                plot.getNotes(),
                plot.getCreatedAt(),
                plot.getUpdatedAt());
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
