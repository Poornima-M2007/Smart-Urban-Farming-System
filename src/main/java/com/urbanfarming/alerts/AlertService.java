package com.urbanfarming.alerts;

import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.Alert;
import com.urbanfarming.model.AlertSeverity;
import com.urbanfarming.model.Crop;
import com.urbanfarming.model.SensorReading;

import java.util.List;
import java.util.Map;

/**
 * Service contract for evaluating microclimate conditions, raising alerts,
 * managing alert listeners, and tracking acknowledgments.
 */
public interface AlertService {

    List<Alert> evaluateReading(Crop crop, SensorReading reading) throws DatabaseException;

    Alert raiseAlert(Alert alert) throws DatabaseException;

    List<Alert> getAllAlerts() throws DatabaseException;

    List<Alert> getUnacknowledgedAlerts() throws DatabaseException;

    List<Alert> getAlertsByCrop(int cropId) throws DatabaseException;

    boolean acknowledgeAlert(int alertId) throws DatabaseException;

    Map<AlertSeverity, Long> getUnacknowledgedCountBySeverity() throws DatabaseException;

    void addListener(AlertListener listener);

    void removeListener(AlertListener listener);
}
