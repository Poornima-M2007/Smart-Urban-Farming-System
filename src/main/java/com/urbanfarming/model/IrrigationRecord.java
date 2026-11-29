package com.urbanfarming.model;

import java.time.LocalDateTime;

/**
 * Domain model representing an irrigation recommendation or completed watering event.
 */
public class IrrigationRecord extends BaseEntity {

    private int cropId;
    private double waterAmountLiters;
    private String method;
    private IrrigationStatus status;
    private LocalDateTime irrigatedAt;
    private String notes;

    public IrrigationRecord() {
        super();
        this.status = IrrigationStatus.RECOMMENDED;
        this.irrigatedAt = LocalDateTime.now();
    }

    public IrrigationRecord(int cropId,
                            double waterAmountLiters,
                            String method,
                            IrrigationStatus status,
                            LocalDateTime irrigatedAt,
                            String notes) {
        super();
        this.cropId = cropId;
        this.waterAmountLiters = waterAmountLiters;
        this.method = method;
        this.status = status != null ? status : IrrigationStatus.RECOMMENDED;
        this.irrigatedAt = irrigatedAt != null ? irrigatedAt : LocalDateTime.now();
        this.notes = notes;
    }

    public IrrigationRecord(int id,
                            LocalDateTime createdAt,
                            int cropId,
                            double waterAmountLiters,
                            String method,
                            IrrigationStatus status,
                            LocalDateTime irrigatedAt,
                            String notes) {
        super(id, createdAt);
        this.cropId = cropId;
        this.waterAmountLiters = waterAmountLiters;
        this.method = method;
        this.status = status != null ? status : IrrigationStatus.RECOMMENDED;
        this.irrigatedAt = irrigatedAt;
        this.notes = notes;
    }

    public int getCropId() {
        return cropId;
    }

    public void setCropId(int cropId) {
        this.cropId = cropId;
    }

    public double getWaterAmountLiters() {
        return waterAmountLiters;
    }

    public void setWaterAmountLiters(double waterAmountLiters) {
        this.waterAmountLiters = waterAmountLiters;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public IrrigationStatus getStatus() {
        return status;
    }

    public void setStatus(IrrigationStatus status) {
        this.status = status;
    }

    public LocalDateTime getIrrigatedAt() {
        return irrigatedAt;
    }

    public void setIrrigatedAt(LocalDateTime irrigatedAt) {
        this.irrigatedAt = irrigatedAt;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    @Override
    public String toString() {
        return String.format(
                "IrrigationRecord{id=%d, cropId=%d, water=%.2fL, method='%s', status=%s, at=%s}",
                getId(), cropId, waterAmountLiters, method, status, irrigatedAt);
    }
}
