package com.urbanfarming.model;

/**
 * Severity levels for microclimate and system alerts.
 */
public enum AlertSeverity {
    INFO("Info"),
    WARNING("Warning"),
    CRITICAL("Critical");

    private final String label;

    AlertSeverity(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
