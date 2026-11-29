package com.urbanfarming.reports;

import com.urbanfarming.model.Alert;
import com.urbanfarming.model.Crop;
import com.urbanfarming.model.IrrigationRecord;
import com.urbanfarming.model.SensorReading;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Immutable data snapshot passed to {@link ReportGenerator} implementations.
 */
public record FarmReportData(
        String farmTitle,
        LocalDateTime generatedAt,
        List<Crop> crops,
        List<SensorReading> readings,
        List<IrrigationRecord> irrigationRecords,
        List<Alert> alerts
) {
    public FarmReportData {
        farmTitle = (farmTitle != null && !farmTitle.isBlank())
                ? farmTitle
                : "Smart Urban Farming and Microclimate Monitoring System";
        generatedAt = generatedAt != null ? generatedAt : LocalDateTime.now();
        crops = crops != null ? List.copyOf(crops) : List.of();
        readings = readings != null ? List.copyOf(readings) : List.of();
        irrigationRecords = irrigationRecords != null ? List.copyOf(irrigationRecords) : List.of();
        alerts = alerts != null ? List.copyOf(alerts) : List.of();
    }
}
