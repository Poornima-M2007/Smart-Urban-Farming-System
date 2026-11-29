package com.urbanfarming.model;

import java.time.LocalDateTime;

/**
 * Domain model representing a microclimate or system alert triggered for a crop.
 */
public class Alert extends BaseEntity {

    private int cropId;
    private AlertType alertType;
    private AlertSeverity severity;
    private String message;
    private boolean acknowledged;

    public Alert() {
        super();
        this.alertType = AlertType.SYSTEM;
        this.severity = AlertSeverity.INFO;
    }

    public Alert(int cropId,
                 AlertType alertType,
                 AlertSeverity severity,
                 String message,
                 boolean acknowledged) {
        super();
        this.cropId = cropId;
        this.alertType = alertType != null ? alertType : AlertType.SYSTEM;
        this.severity = severity != null ? severity : AlertSeverity.INFO;
        this.message = message;
        this.acknowledged = acknowledged;
    }

    public Alert(int id,
                 LocalDateTime createdAt,
                 int cropId,
                 AlertType alertType,
                 AlertSeverity severity,
                 String message,
                 boolean acknowledged) {
        super(id, createdAt);
        this.cropId = cropId;
        this.alertType = alertType != null ? alertType : AlertType.SYSTEM;
        this.severity = severity != null ? severity : AlertSeverity.INFO;
        this.message = message;
        this.acknowledged = acknowledged;
    }

    public int getCropId() {
        return cropId;
    }

    public void setCropId(int cropId) {
        this.cropId = cropId;
    }

    public AlertType getAlertType() {
        return alertType;
    }

    public void setAlertType(AlertType alertType) {
        this.alertType = alertType;
    }

    public AlertSeverity getSeverity() {
        return severity;
    }

    public void setSeverity(AlertSeverity severity) {
        this.severity = severity;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public boolean isAcknowledged() {
        return acknowledged;
    }

    public void setAcknowledged(boolean acknowledged) {
        this.acknowledged = acknowledged;
    }

    @Override
    public String toString() {
        return String.format("Alert{id=%d, cropId=%d, type=%s, severity=%s, ack=%s, msg='%s'}",
                getId(), cropId, alertType, severity, acknowledged, message);
    }
}
