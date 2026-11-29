package com.urbanfarming.reports;

import com.urbanfarming.model.Alert;
import com.urbanfarming.model.AlertSeverity;
import com.urbanfarming.model.Crop;
import com.urbanfarming.model.IrrigationRecord;
import com.urbanfarming.model.IrrigationStatus;
import com.urbanfarming.model.SensorReading;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Generates a human-readable plain-text summary report of crops, latest sensor
 * measurements, irrigation totals, and alert statistics.
 */
public class TextSummaryReportGenerator extends AbstractReportGenerator {

    @Override
    public String getFormatName() {
        return "Plain Text Summary (.txt)";
    }

    @Override
    public String getFileExtension() {
        return "txt";
    }

    @Override
    public String generateContent(FarmReportData data) {
        StringBuilder sb = new StringBuilder();
        Map<Integer, String> cropNames = buildCropNameLookup(data);

        sb.append("========================================================================\n");
        sb.append("  ").append(data.farmTitle().toUpperCase()).append('\n');
        sb.append("  MICROCLIMATE, IRRIGATION & ALERT EXECUTIVE REPORT\n");
        sb.append("  Generated: ").append(formatDateTime(data.generatedAt())).append('\n');
        sb.append("========================================================================\n\n");

        long simulatedCount = data.readings().stream().filter(SensorReading::isSimulated).count();
        long manualCount = data.readings().size() - simulatedCount;

        // 1. Overview counts
        sb.append("1. EXECUTIVE SUMMARY\n");
        sb.append("------------------------------------------------------------------------\n");
        sb.append(String.format("  Registered Crops         : %d%n", data.crops().size()));
        sb.append(String.format("  Total Sensor Readings    : %d (Manual: %d, Simulated: %d)%n",
                data.readings().size(), manualCount, simulatedCount));
        sb.append(String.format("  Irrigation Records       : %d%n", data.irrigationRecords().size()));
        sb.append(String.format("  Total Alerts Logged      : %d%n%n", data.alerts().size()));

        // 2. Crop & Latest Microclimate Snapshot
        sb.append("2. CROP MICROCLIMATE SNAPSHOT\n");
        sb.append("------------------------------------------------------------------------\n");
        if (data.crops().isEmpty()) {
            sb.append("  No crops registered.\n\n");
        } else {
            Map<Integer, Optional<SensorReading>> latestByCrop = data.readings().stream()
                    .collect(Collectors.groupingBy(
                            SensorReading::getCropId,
                            Collectors.maxBy(Comparator.comparing(SensorReading::getRecordedAt))));
            for (Crop crop : data.crops()) {
                sb.append(String.format("  [%d] %-24s | Optimal: %.1f-%.1f C | %.0f-%.0f%% RH | %.0f-%.0f%% Soil%n",
                        crop.getId(), crop,
                        crop.getOptimalTempMin(), crop.getOptimalTempMax(),
                        crop.getOptimalHumidityMin(), crop.getOptimalHumidityMax(),
                        crop.getOptimalMoistureMin(), crop.getOptimalMoistureMax()));
                Optional<SensorReading> latest = latestByCrop.getOrDefault(crop.getId(), Optional.empty());
                if (latest.isPresent()) {
                    SensorReading sr = latest.get();
                    String sourceTag = sr.isSimulated() ? "SIMULATED" : "MANUAL";
                    sb.append(String.format("      Latest (%s @ %s): Temp %.1f C | Humidity %.1f%% | Soil %.1f%% | Light %.0f lux%n",
                            sourceTag,
                            formatDateTime(sr.getRecordedAt()),
                            sr.getTemperatureCelsius(), sr.getHumidityPercent(),
                            sr.getSoilMoisturePercent(), sr.getLightIntensityLux()));
                } else {
                    sb.append("      Latest: No readings recorded yet.\n");
                }
            }
            sb.append('\n');
        }

        // 3. Irrigation Summary
        sb.append("3. IRRIGATION SUMMARY\n");
        sb.append("------------------------------------------------------------------------\n");
        double totalCompletedLiters = data.irrigationRecords().stream()
                .filter(r -> r.getStatus() == IrrigationStatus.COMPLETED)
                .mapToDouble(IrrigationRecord::getWaterAmountLiters)
                .sum();
        long pendingRecommendations = data.irrigationRecords().stream()
                .filter(r -> r.getStatus() == IrrigationStatus.RECOMMENDED)
                .count();
        sb.append(String.format("  Total Water Applied (Completed) : %.2f liters%n", totalCompletedLiters));
        sb.append(String.format("  Pending Recommendations         : %d%n%n", pendingRecommendations));

        // 4. Alert Breakdown
        sb.append("4. ALERT BREAKDOWN\n");
        sb.append("------------------------------------------------------------------------\n");
        Map<AlertSeverity, Long> bySeverity = data.alerts().stream()
                .collect(Collectors.groupingBy(
                        Alert::getSeverity,
                        () -> new EnumMap<>(AlertSeverity.class),
                        Collectors.counting()));
        long unacknowledgedCount = data.alerts().stream().filter(a -> !a.isAcknowledged()).count();

        for (AlertSeverity severity : AlertSeverity.values()) {
            sb.append(String.format("  %-12s : %d%n", severity.getLabel(), bySeverity.getOrDefault(severity, 0L)));
        }
        sb.append(String.format("  %-12s : %d%n%n", "Active", unacknowledgedCount));

        if (!data.alerts().isEmpty()) {
            sb.append("Recent Alerts:\n");
            data.alerts().stream().limit(12).forEach(alert -> sb.append(String.format(
                    "  * [%-8s] (%s) %s | %s [%s]%n",
                    alert.getSeverity(),
                    cropNames.getOrDefault(alert.getCropId(), "Crop #" + alert.getCropId()),
                    alert.getMessage(),
                    formatDateTime(alert.getCreatedAt()),
                    alert.isAcknowledged() ? "Acknowledged" : "Active")));
        }

        return sb.toString();
    }
}
