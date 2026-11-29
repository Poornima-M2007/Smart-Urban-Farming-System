package com.urbanfarming.alerts;

import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.exceptions.InvalidSensorReadingException;
import com.urbanfarming.model.Crop;
import com.urbanfarming.model.SensorReading;
import com.urbanfarming.service.CropService;
import com.urbanfarming.service.IrrigationService;
import com.urbanfarming.service.MonitoringService;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Multithreaded background scheduler that periodically polls crops, optionally records
 * simulated microclimate readings, evaluates thresholds, and updates irrigation needs.
 */
public class AlertMonitorScheduler {

    private final CropService cropService;
    private final MonitoringService monitoringService;
    private final IrrigationService irrigationService;
    private final AlertService alertService;
    private final AtomicBoolean running = new AtomicBoolean(false);

    private ScheduledExecutorService executor;
    private Runnable onCycleComplete;
    private Consumer<Exception> onError;

    public AlertMonitorScheduler(CropService cropService,
                                 MonitoringService monitoringService,
                                 IrrigationService irrigationService,
                                 AlertService alertService) {
        this.cropService = cropService;
        this.monitoringService = monitoringService;
        this.irrigationService = irrigationService;
        this.alertService = alertService;
    }

    public void setOnCycleComplete(Runnable onCycleComplete) {
        this.onCycleComplete = onCycleComplete;
    }

    public void setOnError(Consumer<Exception> onError) {
        this.onError = onError;
    }

    public synchronized void start(long intervalSeconds, boolean simulateReadings) {
        if (running.get()) {
            return;
        }
        long safeInterval = Math.max(2L, intervalSeconds);
        executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "microclimate-monitor-thread");
            thread.setDaemon(true);
            return thread;
        });
        running.set(true);
        executor.scheduleAtFixedRate(() -> runMonitoringCycle(simulateReadings),
                1L, safeInterval, TimeUnit.SECONDS);
    }

    public synchronized void stop() {
        running.set(false);
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    public boolean isRunning() {
        return running.get();
    }

    /**
     * Executes a single monitoring pass across all registered crops.
     */
    public void runMonitoringCycle(boolean simulateReadings) {
        try {
            List<Crop> crops = cropService.getAllCrops();
            for (Crop crop : crops) {
                if (simulateReadings) {
                    monitoringService.generateSimulatedReading(crop.getId());
                } else {
                    Optional<SensorReading> latest = monitoringService.getLatestReadingForCrop(crop.getId());
                    if (latest.isPresent()) {
                        alertService.evaluateReading(crop, latest.get());
                    }
                }
                irrigationService.evaluateIrrigationNeed(crop.getId());
            }
            if (onCycleComplete != null) {
                onCycleComplete.run();
            }
        } catch (DatabaseException | InvalidSensorReadingException e) {
            if (onError != null) {
                onError.accept(e);
            }
        }
    }
}
