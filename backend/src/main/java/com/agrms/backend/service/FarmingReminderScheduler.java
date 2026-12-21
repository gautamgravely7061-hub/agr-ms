package com.agrms.backend.service;

import com.agrms.backend.entity.*;
import com.agrms.backend.entity.enums.IrrigationStatus;
import com.agrms.backend.entity.enums.NotificationCategory;
import com.agrms.backend.repository.*;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Generates timezone-safe (UTC), idempotent in-app farming reminders for irrigation,
 * fertilizer checks, pest/field monitoring, and upcoming harvest windows.
 */
@Service
public class FarmingReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(FarmingReminderScheduler.class);

    private final IrrigationScheduleRepository irrigationRepository;
    private final CropRepository cropRepository;
    private final CropMonitoringLogRepository monitoringLogRepository;
    private final FertilizerLogRepository fertilizerLogRepository;
    private final NotificationRepository notificationRepository;

    public FarmingReminderScheduler(
            IrrigationScheduleRepository irrigationRepository,
            CropRepository cropRepository,
            CropMonitoringLogRepository monitoringLogRepository,
            FertilizerLogRepository fertilizerLogRepository,
            NotificationRepository notificationRepository) {
        this.irrigationRepository = irrigationRepository;
        this.cropRepository = cropRepository;
        this.monitoringLogRepository = monitoringLogRepository;
        this.fertilizerLogRepository = fertilizerLogRepository;
        this.notificationRepository = notificationRepository;
    }

    @Scheduled(cron = "${app.reminders.cron:0 0 */6 * * *}", zone = "UTC")
    @Transactional
    public void runScheduledCheck() {
        int created = generateDueReminders(LocalDate.now(ZoneOffset.UTC));
        if (created > 0) {
            log.info("FarmingReminderScheduler created {} reminder notification(s).", created);
        }
    }

    @Transactional
    public int generateDueReminders(LocalDate todayUtc) {
        int created = 0;

        // 1. Irrigation reminders due today or tomorrow
        List<IrrigationScheduleEntity> dueIrrigations = irrigationRepository.findDueSchedules(
                IrrigationStatus.SCHEDULED, todayUtc, todayUtc.plusDays(1));
        for (IrrigationScheduleEntity ir : dueIrrigations) {
            String dedupeKey = "rem-irrig-" + ir.getId() + "-" + ir.getScheduledDate();
            String msg = "Scheduled irrigation for " + ir.getCrop().getCropName()
                    + " (" + ir.getCrop().getPlot().getPlotName() + ") on " + ir.getScheduledDate()
                    + (ir.getWaterAmountLiters() != null ? " — " + ir.getWaterAmountLiters() + " L." : ".");
            if (createIfAbsent(
                    ir.getCrop().getFarmer().getUser(),
                    NotificationCategory.IRRIGATION_REMINDER,
                    "Irrigation Reminder: " + ir.getCrop().getCropName(),
                    msg,
                    dedupeKey,
                    ir.getScheduledDate().atStartOfDay(ZoneOffset.UTC).toInstant())) {
                created++;
            }
        }

        // 2. Harvest windows, pest checks, and fertilizer checks for active crops
        List<CropEntity> activeCrops = cropRepository.findAllActiveWithFarmerAndUser();
        Instant fourteenDaysAgo = todayUtc.minusDays(14).atStartOfDay(ZoneOffset.UTC).toInstant();
        LocalDate weekStart = todayUtc.with(DayOfWeek.MONDAY);

        for (CropEntity crop : activeCrops) {
            UserEntity user = crop.getFarmer().getUser();

            // Expected harvest within next 7 days
            if (crop.getExpectedHarvestDate() != null
                    && !crop.getExpectedHarvestDate().isBefore(todayUtc)
                    && !crop.getExpectedHarvestDate().isAfter(todayUtc.plusDays(7))) {
                String dedupeKey = "rem-harvest-" + crop.getId() + "-" + crop.getExpectedHarvestDate();
                if (createIfAbsent(
                        user,
                        NotificationCategory.HARVEST_WINDOW,
                        "Upcoming Harvest Window: " + crop.getCropName(),
                        crop.getCropName() + " on " + crop.getPlot().getPlotName()
                                + " has expected harvest date " + crop.getExpectedHarvestDate() + ".",
                        dedupeKey,
                        crop.getExpectedHarvestDate().atStartOfDay(ZoneOffset.UTC).toInstant())) {
                    created++;
                }
            }

            // Pest/health check reminder if planted >= 7 days ago with no log in last 14 days
            if (!crop.getPlantingDate().isAfter(todayUtc.minusDays(7))) {
                List<CropMonitoringLogEntity> logs =
                        monitoringLogRepository.findByCropIdOrderByObservedAtDescIdDesc(crop.getId());
                boolean recentlyMonitored = !logs.isEmpty() && logs.get(0).getObservedAt().isAfter(fourteenDaysAgo);
                if (!recentlyMonitored) {
                    String dedupeKey = "rem-pest-" + crop.getId() + "-" + weekStart;
                    if (createIfAbsent(
                            user,
                            NotificationCategory.PEST_CHECK,
                            "Pest & Health Check Due: " + crop.getCropName(),
                            "No field monitoring log recorded in the past 14 days for "
                                    + crop.getCropName() + " (" + crop.getPlot().getPlotName() + ").",
                            dedupeKey,
                            todayUtc.atStartOfDay(ZoneOffset.UTC).toInstant())) {
                        created++;
                    }
                }
            }

            // Initial fertilizer log check if planted >= 21 days ago with 0 fertilizer logs
            if (!crop.getPlantingDate().isAfter(todayUtc.minusDays(21))) {
                List<FertilizerLogEntity> ferts =
                        fertilizerLogRepository.findByCropIdOrderByAppliedAtDescCreatedAtDesc(crop.getId());
                if (ferts.isEmpty()) {
                    String dedupeKey = "rem-fert-init-" + crop.getId();
                    if (createIfAbsent(
                            user,
                            NotificationCategory.FERTILIZER_REMINDER,
                            "Fertilizer Schedule Check: " + crop.getCropName(),
                            crop.getCropName() + " was planted on " + crop.getPlantingDate()
                                    + " with no fertilizer application logged yet.",
                            dedupeKey,
                            todayUtc.atStartOfDay(ZoneOffset.UTC).toInstant())) {
                        created++;
                    }
                }
            }
        }

        return created;
    }

    private boolean createIfAbsent(
            UserEntity user,
            NotificationCategory category,
            String title,
            String message,
            String dedupeKey,
            Instant scheduledFor) {
        if (notificationRepository.existsByDedupeKey(dedupeKey)) {
            return false;
        }
        NotificationEntity notif = new NotificationEntity();
        notif.setUser(user);
        notif.setCategory(category);
        notif.setTitle(title);
        notif.setMessage(message);
        notif.setDemo(false);
        notif.setDedupeKey(dedupeKey);
        notif.setScheduledFor(scheduledFor);
        notificationRepository.save(notif);
        return true;
    }
}
