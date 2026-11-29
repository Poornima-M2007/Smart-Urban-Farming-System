package com.urbanfarming.model;

/**
 * Lifecycle status of an irrigation recommendation or action.
 */
public enum IrrigationStatus {
    RECOMMENDED("Recommended"),
    COMPLETED("Completed"),
    SKIPPED("Skipped");

    private final String label;

    IrrigationStatus(String label) {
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
