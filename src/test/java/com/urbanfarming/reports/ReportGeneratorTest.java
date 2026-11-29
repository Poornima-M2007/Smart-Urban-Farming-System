package com.urbanfarming.reports;

import com.urbanfarming.model.Alert;
import com.urbanfarming.model.AlertSeverity;
import com.urbanfarming.model.AlertType;
import com.urbanfarming.model.Crop;
import com.urbanfarming.model.IrrigationRecord;
import com.urbanfarming.model.IrrigationStatus;
import com.urbanfarming.model.SensorReading;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportGeneratorTest {

    @TempDir
    Path tempDir;

    @Test
    void textAndCsvGeneratorsExportReadableFiles() throws IOException {
        LocalDateTime now = LocalDateTime.of(2026, 11, 26, 10, 30, 0);
        Crop crop = new Crop(1, now, "Spinach", "Baby Leaf",
                15, 25, 50, 75, 45, 70, LocalDate.of(2026, 11, 1), "Zone 1");
        SensorReading manualReading = new SensorReading(10, now, 1, 22.5, 62.0, 48.0, 14000.0, false, now);
        SensorReading simReading = new SensorReading(11, now, 1, 23.0, 60.0, 47.0, 15000.0, true, now.plusMinutes(5));
        IrrigationRecord irrigation = new IrrigationRecord(5, now, 1, 3.5, "Drip Irrigation",
                IrrigationStatus.COMPLETED, now, "Morning cycle, completed");
        Alert alert = new Alert(8, now, 1, AlertType.TEMPERATURE_HIGH, AlertSeverity.WARNING,
                "Spinach: Temperature \"slightly\" high, check fan", false);

        FarmReportData data = new FarmReportData(
                "Smart Urban Farming Test", now,
                List.of(crop), List.of(manualReading, simReading), List.of(irrigation), List.of(alert));

        ReportGenerator textGen = new TextSummaryReportGenerator();
        Path txtFile = textGen.exportReport(tempDir.resolve("summary.txt"), data);
        String txtContent = Files.readString(txtFile);
        assertTrue(txtContent.contains("Spinach (Baby Leaf)"));
        assertTrue(txtContent.contains("Manual: 1, Simulated: 1"));
        assertTrue(txtContent.contains("3.50 liters"));

        ReportGenerator csvGen = new CsvReportGenerator();
        Path csvFile = csvGen.exportReport(tempDir.resolve("export.csv"), data);
        String csvContent = Files.readString(csvFile);
        assertTrue(csvContent.contains("SENSOR_READING,10,1"));
        assertTrue(csvContent.contains(",MANUAL,"));
        assertTrue(csvContent.contains(",SIMULATED,"));
        assertTrue(csvContent.contains("\"Spinach: Temperature \"\"slightly\"\" high, check fan\""));
    }
}
