package com.urbanfarming.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Domain model representing a crop or planting zone along with its optimal
 * microclimate thresholds.
 */
public class Crop extends BaseEntity {

    private String name;
    private String variety;
    private double optimalTempMin;
    private double optimalTempMax;
    private double optimalHumidityMin;
    private double optimalHumidityMax;
    private double optimalMoistureMin;
    private double optimalMoistureMax;
    private LocalDate plantedDate;
    private String notes;

    public Crop() {
        super();
        this.plantedDate = LocalDate.now();
    }

    public Crop(String name,
                String variety,
                double optimalTempMin,
                double optimalTempMax,
                double optimalHumidityMin,
                double optimalHumidityMax,
                double optimalMoistureMin,
                double optimalMoistureMax,
                LocalDate plantedDate,
                String notes) {
        super();
        this.name = name;
        this.variety = variety;
        this.optimalTempMin = optimalTempMin;
        this.optimalTempMax = optimalTempMax;
        this.optimalHumidityMin = optimalHumidityMin;
        this.optimalHumidityMax = optimalHumidityMax;
        this.optimalMoistureMin = optimalMoistureMin;
        this.optimalMoistureMax = optimalMoistureMax;
        this.plantedDate = plantedDate != null ? plantedDate : LocalDate.now();
        this.notes = notes;
    }

    public Crop(int id,
                LocalDateTime createdAt,
                String name,
                String variety,
                double optimalTempMin,
                double optimalTempMax,
                double optimalHumidityMin,
                double optimalHumidityMax,
                double optimalMoistureMin,
                double optimalMoistureMax,
                LocalDate plantedDate,
                String notes) {
        super(id, createdAt);
        this.name = name;
        this.variety = variety;
        this.optimalTempMin = optimalTempMin;
        this.optimalTempMax = optimalTempMax;
        this.optimalHumidityMin = optimalHumidityMin;
        this.optimalHumidityMax = optimalHumidityMax;
        this.optimalMoistureMin = optimalMoistureMin;
        this.optimalMoistureMax = optimalMoistureMax;
        this.plantedDate = plantedDate;
        this.notes = notes;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getVariety() {
        return variety;
    }

    public void setVariety(String variety) {
        this.variety = variety;
    }

    public double getOptimalTempMin() {
        return optimalTempMin;
    }

    public void setOptimalTempMin(double optimalTempMin) {
        this.optimalTempMin = optimalTempMin;
    }

    public double getOptimalTempMax() {
        return optimalTempMax;
    }

    public void setOptimalTempMax(double optimalTempMax) {
        this.optimalTempMax = optimalTempMax;
    }

    public double getOptimalHumidityMin() {
        return optimalHumidityMin;
    }

    public void setOptimalHumidityMin(double optimalHumidityMin) {
        this.optimalHumidityMin = optimalHumidityMin;
    }

    public double getOptimalHumidityMax() {
        return optimalHumidityMax;
    }

    public void setOptimalHumidityMax(double optimalHumidityMax) {
        this.optimalHumidityMax = optimalHumidityMax;
    }

    public double getOptimalMoistureMin() {
        return optimalMoistureMin;
    }

    public void setOptimalMoistureMin(double optimalMoistureMin) {
        this.optimalMoistureMin = optimalMoistureMin;
    }

    public double getOptimalMoistureMax() {
        return optimalMoistureMax;
    }

    public void setOptimalMoistureMax(double optimalMoistureMax) {
        this.optimalMoistureMax = optimalMoistureMax;
    }

    public LocalDate getPlantedDate() {
        return plantedDate;
    }

    public void setPlantedDate(LocalDate plantedDate) {
        this.plantedDate = plantedDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    @Override
    public String toString() {
        String varietySuffix = (variety != null && !variety.isBlank()) ? " (" + variety + ")" : "";
        return (name != null ? name : "Crop #" + getId()) + varietySuffix;
    }
}
