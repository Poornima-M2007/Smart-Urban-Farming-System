package com.urbanfarming.utils;

import com.urbanfarming.exceptions.InvalidSensorReadingException;
import com.urbanfarming.model.Crop;
import com.urbanfarming.model.IrrigationRecord;
import com.urbanfarming.model.IrrigationStatus;
import com.urbanfarming.model.SensorReading;

/**
 * Shared validation helpers for domain entities and sensor inputs.
 */
public final class ValidationUtils {

    private ValidationUtils() {
    }

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank.");
        }
        return value.trim();
    }

    public static void validateCrop(Crop crop) {
        if (crop == null) {
            throw new IllegalArgumentException("Crop must not be null.");
        }
        crop.setName(requireNonBlank(crop.getName(), "Crop name"));
        if (crop.getOptimalTempMin() > crop.getOptimalTempMax()) {
            throw new IllegalArgumentException("Optimal minimum temperature cannot exceed maximum temperature.");
        }
        validatePercentageRange(crop.getOptimalHumidityMin(), crop.getOptimalHumidityMax(), "Optimal humidity");
        validatePercentageRange(crop.getOptimalMoistureMin(), crop.getOptimalMoistureMax(), "Optimal soil moisture");
    }

    public static void validateSensorReading(SensorReading reading) throws InvalidSensorReadingException {
        if (reading == null) {
            throw new InvalidSensorReadingException("Sensor reading must not be null.");
        }
        if (reading.getCropId() <= 0) {
            throw new InvalidSensorReadingException("Sensor reading must reference a valid crop ID (> 0).");
        }
        double temp = reading.getTemperatureCelsius();
        double humidity = reading.getHumidityPercent();
        double moisture = reading.getSoilMoisturePercent();
        double light = reading.getLightIntensityLux();

        if (!Double.isFinite(temp) || temp < -50.0 || temp > 80.0) {
            throw new InvalidSensorReadingException(
                    String.format("Temperature %.2f C is outside valid sensor range (-50.0 to 80.0 C).", temp));
        }
        if (!Double.isFinite(humidity) || humidity < 0.0 || humidity > 100.0) {
            throw new InvalidSensorReadingException(
                    String.format("Humidity %.2f%% is outside valid range (0.0 to 100.0%%).", humidity));
        }
        if (!Double.isFinite(moisture) || moisture < 0.0 || moisture > 100.0) {
            throw new InvalidSensorReadingException(
                    String.format("Soil moisture %.2f%% is outside valid range (0.0 to 100.0%%).", moisture));
        }
        if (!Double.isFinite(light) || light < 0.0 || light > 200000.0) {
            throw new InvalidSensorReadingException(
                    String.format("Light intensity %.2f lux is outside valid range (0.0 to 200000.0 lux).", light));
        }
    }

    public static void validateIrrigationRecord(IrrigationRecord record) {
        if (record == null) {
            throw new IllegalArgumentException("Irrigation record must not be null.");
        }
        if (record.getCropId() <= 0) {
            throw new IllegalArgumentException("Irrigation record must reference a valid crop ID (> 0).");
        }
        if (!Double.isFinite(record.getWaterAmountLiters()) || record.getWaterAmountLiters() < 0.0) {
            throw new IllegalArgumentException("Water amount must be zero or positive.");
        }
        if (record.getStatus() == IrrigationStatus.COMPLETED && record.getWaterAmountLiters() <= 0.0) {
            throw new IllegalArgumentException("Completed irrigation must have water amount greater than 0 liters.");
        }
        record.setMethod(requireNonBlank(record.getMethod(), "Irrigation method"));
    }

    private static void validatePercentageRange(double min, double max, String label) {
        if (min < 0.0 || max > 100.0 || min > max) {
            throw new IllegalArgumentException(
                    label + " range must be within 0-100% with min <= max.");
        }
    }
}
