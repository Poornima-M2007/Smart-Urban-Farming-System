package com.urbanfarming.alerts;

import com.urbanfarming.model.Alert;

/**
 * Observer callback invoked when a new {@link Alert} is raised.
 */
@FunctionalInterface
public interface AlertListener {

    void onAlertRaised(Alert alert);
}
