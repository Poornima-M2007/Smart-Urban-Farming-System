package com.urbanfarming.reports;

import com.urbanfarming.model.Alert;
import com.urbanfarming.model.IrrigationRecord;
import com.urbanfarming.model.SensorReading;

import java.util.Map;

/**
 * Generates a structured CSV export containing sensor readings, irrigation records,
 * and alerts for external analysis in Excel or Google Sheets.
 */
public class CsvReportGenerator extends AbstractReportGenerator {

    @Override
    public String getFormatName() {
        return "CSV Data Export (.csv)";
    }

    @Override
    public String getFileExtension() {
        return "csv";
    }

    @Override
    public String generateContent(FarmReportData data) {
        StringBuilder sb = new StringBuilder();
        Map<Integer, String> cropNames = buildCropNameLookup(data);

        sb.append("Section,RecordID,CropID,CropName,Metric1,Metric2,Metric3,Metric4,StatusOrSeverity,Timestamp,NotesOrMessage\n");

        for (SensorReading reading : data.readings()) {
            sb.append(joinCsv(
                    "SENSOR_READING",
                    String.valueOf(reading.getId()),
                    String.valueOf(reading.getCropId()),
                    cropNames.getOrDefault(reading.getCropId(), ""),
                    String.format("%.2f C", reading.getTemperatureCelsius()),
                    String.format("%.2f %%", reading.getHumidityPercent()),
                    String.format("%.2f %%", reading.getSoilMoisturePercent()),
                    String.format("%.1f lux", reading.getLightIntensityLux()),
                    reading.isSimulated() ? "SIMULATED" : "MANUAL",
                    formatDateTime(reading.getRecordedAt()),
                    ""
            )).append('\n');
        }

        for (IrrigationRecord record : data.irrigationRecords()) {
            sb.append(joinCsv(
                    "IRRIGATION",
                    String.valueOf(record.getId()),
                    String.valueOf(record.getCropId()),
                    cropNames.getOrDefault(record.getCropId(), ""),
                    String.format("%.2f L", record.getWaterAmountLiters()),
                    record.getMethod(),
                    "",
                    "",
                    record.getStatus().name(),
                    formatDateTime(record.getIrrigatedAt()),
                    record.getNotes()
            )).append('\n');
        }

        for (Alert alert : data.alerts()) {
            sb.append(joinCsv(
                    "ALERT",
                    String.valueOf(alert.getId()),
                    String.valueOf(alert.getCropId()),
                    cropNames.getOrDefault(alert.getCropId(), ""),
                    alert.getAlertType().name(),
                    alert.isAcknowledged() ? "ACKNOWLEDGED" : "ACTIVE",
                    "",
                    "",
                    alert.getSeverity().name(),
                    formatDateTime(alert.getCreatedAt()),
                    alert.getMessage()
            )).append('\n');
        }

        return sb.toString();
    }

    private String joinCsv(String... fields) {
        StringBuilder row = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                row.append(',');
            }
            row.append(escapeCsv(fields[i]));
        }
        return row.toString();
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
