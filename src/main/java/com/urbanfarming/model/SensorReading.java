package com.urbanfarming.model;

import java.time.LocalDateTime;

/**
 * Domain model representing a microclimate sensor reading associated with a crop.
 */
public class SensorReading extends BaseEntity {

    private int cropId;
    private double temperatureCelsius;
    private double humidityPercent;
    private double soilMoisturePercent;
    private double lightIntensityLux;
    private boolean simulated;
    private LocalDateTime recordedAt;

    public SensorReading() {
        super();
        this.recordedAt = LocalDateTime.now();
    }

    public SensorReading(int cropId,
                         double temperatureCelsius,
                         double humidityPercent,
                         double soilMoisturePercent,
                         double lightIntensityLux,
                         LocalDateTime recordedAt) {
        this(cropId, temperatureCelsius, humidityPercent, soilMoisturePercent, lightIntensityLux, false, recordedAt);
    }

    public SensorReading(int cropId,
                         double temperatureCelsius,
                         double humidityPercent,
                         double soilMoisturePercent,
                         double lightIntensityLux,
                         boolean simulated,
                         LocalDateTime recordedAt) {
        super();
        this.cropId = cropId;
        this.temperatureCelsius = temperatureCelsius;
        this.humidityPercent = humidityPercent;
        this.soilMoisturePercent = soilMoisturePercent;
        this.lightIntensityLux = lightIntensityLux;
        this.simulated = simulated;
        this.recordedAt = recordedAt != null ? recordedAt : LocalDateTime.now();
    }

    public SensorReading(int id,
                         LocalDateTime createdAt,
                         int cropId,
                         double temperatureCelsius,
                         double humidityPercent,
                         double soilMoisturePercent,
                         double lightIntensityLux,
                         LocalDateTime recordedAt) {
        this(id, createdAt, cropId, temperatureCelsius, humidityPercent, soilMoisturePercent, lightIntensityLux, false, recordedAt);
    }

    public SensorReading(int id,
                         LocalDateTime createdAt,
                         int cropId,
                         double temperatureCelsius,
                         double humidityPercent,
                         double soilMoisturePercent,
                         double lightIntensityLux,
                         boolean simulated,
                         LocalDateTime recordedAt) {
        super(id, createdAt);
        this.cropId = cropId;
        this.temperatureCelsius = temperatureCelsius;
        this.humidityPercent = humidityPercent;
        this.soilMoisturePercent = soilMoisturePercent;
        this.lightIntensityLux = lightIntensityLux;
        this.simulated = simulated;
        this.recordedAt = recordedAt != null ? recordedAt : LocalDateTime.now();
    }

    public int getCropId() {
        return cropId;
    }

    public void setCropId(int cropId) {
        this.cropId = cropId;
    }

    public double getTemperatureCelsius() {
        return temperatureCelsius;
    }

    public void setTemperatureCelsius(double temperatureCelsius) {
        this.temperatureCelsius = temperatureCelsius;
    }

    public double getHumidityPercent() {
        return humidityPercent;
    }

    public void setHumidityPercent(double humidityPercent) {
        this.humidityPercent = humidityPercent;
    }

    public double getSoilMoisturePercent() {
        return soilMoisturePercent;
    }

    public void setSoilMoisturePercent(double soilMoisturePercent) {
        this.soilMoisturePercent = soilMoisturePercent;
    }

    public double getLightIntensityLux() {
        return lightIntensityLux;
    }

    public void setLightIntensityLux(double lightIntensityLux) {
        this.lightIntensityLux = lightIntensityLux;
    }

    public boolean isSimulated() {
        return simulated;
    }

    public void setSimulated(boolean simulated) {
        this.simulated = simulated;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(LocalDateTime recordedAt) {
        this.recordedAt = recordedAt;
    }

    @Override
    public String toString() {
        return String.format(
                "SensorReading{id=%d, cropId=%d, temp=%.1fC, humidity=%.1f%%, moisture=%.1f%%, light=%.0f lux, at=%s}",
                getId(), cropId, temperatureCelsius, humidityPercent, soilMoisturePercent, lightIntensityLux, recordedAt);
    }
}
