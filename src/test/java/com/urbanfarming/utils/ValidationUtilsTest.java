package com.urbanfarming.utils;

import com.urbanfarming.exceptions.InvalidSensorReadingException;
import com.urbanfarming.model.Crop;
import com.urbanfarming.model.SensorReading;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidationUtilsTest {

    @Test
    void validateCropAcceptsValidRanges() {
        Crop crop = new Crop("Basil", "Genovese", 18, 28, 50, 75, 40, 70, LocalDate.now(), "Indoor tray");
        assertDoesNotThrow(() -> ValidationUtils.validateCrop(crop));
    }

    @Test
    void validateCropRejectsBlankNameOrInvertedRange() {
        Crop blankName = new Crop("   ", "Genovese", 18, 28, 50, 75, 40, 70, LocalDate.now(), null);
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.validateCrop(blankName));

        Crop badTemp = new Crop("Tomato", "Cherry", 30, 20, 50, 75, 40, 70, LocalDate.now(), null);
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.validateCrop(badTemp));
    }

    @Test
    void validateSensorReadingAcceptsValidValues() {
        SensorReading reading = new SensorReading(1, 24.5, 62.0, 55.0, 12000.0, LocalDateTime.now());
        assertDoesNotThrow(() -> ValidationUtils.validateSensorReading(reading));
    }

    @Test
    void validateSensorReadingRejectsOutOfBoundsValues() {
        SensorReading badHumidity = new SensorReading(1, 24.5, 105.0, 55.0, 12000.0, LocalDateTime.now());
        assertThrows(InvalidSensorReadingException.class, () -> ValidationUtils.validateSensorReading(badHumidity));

        SensorReading badMoisture = new SensorReading(1, 24.5, 60.0, -5.0, 12000.0, LocalDateTime.now());
        assertThrows(InvalidSensorReadingException.class, () -> ValidationUtils.validateSensorReading(badMoisture));

        SensorReading nanTemp = new SensorReading(1, Double.NaN, 60.0, 50.0, 12000.0, LocalDateTime.now());
        assertThrows(InvalidSensorReadingException.class, () -> ValidationUtils.validateSensorReading(nanTemp));
    }
}
