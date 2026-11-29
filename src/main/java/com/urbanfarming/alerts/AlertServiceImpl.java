package com.urbanfarming.alerts;

import com.urbanfarming.dao.AlertDao;
import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.Alert;
import com.urbanfarming.model.AlertSeverity;
import com.urbanfarming.model.AlertType;
import com.urbanfarming.model.Crop;
import com.urbanfarming.model.SensorReading;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * Default implementation of {@link AlertService} evaluating microclimate readings
 * against crop thresholds and notifying registered {@link AlertListener} observers.
 */
public class AlertServiceImpl implements AlertService {

    private final AlertDao alertDao;
    private final CopyOnWriteArrayList<AlertListener> listeners = new CopyOnWriteArrayList<>();

    public AlertServiceImpl(AlertDao alertDao) {
        this.alertDao = alertDao;
    }

    @Override
    public List<Alert> evaluateReading(Crop crop, SensorReading reading) throws DatabaseException {
        if (crop == null || reading == null) {
            return List.of();
        }
        List<Alert> triggered = new ArrayList<>();

        checkRange(crop, reading.getTemperatureCelsius(),
                crop.getOptimalTempMin(), crop.getOptimalTempMax(),
                AlertType.TEMPERATURE_LOW, AlertType.TEMPERATURE_HIGH,
                5.0, "Temperature", "C", triggered);

        checkRange(crop, reading.getHumidityPercent(),
                crop.getOptimalHumidityMin(), crop.getOptimalHumidityMax(),
                AlertType.HUMIDITY_LOW, AlertType.HUMIDITY_HIGH,
                15.0, "Humidity", "%", triggered);

        checkRange(crop, reading.getSoilMoisturePercent(),
                crop.getOptimalMoistureMin(), crop.getOptimalMoistureMax(),
                AlertType.SOIL_MOISTURE_LOW, AlertType.SOIL_MOISTURE_HIGH,
                15.0, "Soil moisture", "%", triggered);

        return triggered;
    }

    private void checkRange(Crop crop,
                            double actualValue,
                            double minValue,
                            double maxValue,
                            AlertType lowType,
                            AlertType highType,
                            double criticalMargin,
                            String metricLabel,
                            String unit,
                            List<Alert> triggered) throws DatabaseException {
        if (actualValue < minValue) {
            if (alertDao.existsUnacknowledged(crop.getId(), lowType)) {
                return;
            }
            double deficit = minValue - actualValue;
            AlertSeverity severity = deficit >= criticalMargin ? AlertSeverity.CRITICAL : AlertSeverity.WARNING;
            String message = String.format("%s: %s %.1f%s is below minimum %.1f%s.",
                    crop.getName(), metricLabel, actualValue, unit, minValue, unit);
            triggered.add(raiseAlert(new Alert(crop.getId(), lowType, severity, message, false)));
        } else if (actualValue > maxValue) {
            if (alertDao.existsUnacknowledged(crop.getId(), highType)) {
                return;
            }
            double excess = actualValue - maxValue;
            AlertSeverity severity = excess >= criticalMargin ? AlertSeverity.CRITICAL : AlertSeverity.WARNING;
            String message = String.format("%s: %s %.1f%s exceeds maximum %.1f%s.",
                    crop.getName(), metricLabel, actualValue, unit, maxValue, unit);
            triggered.add(raiseAlert(new Alert(crop.getId(), highType, severity, message, false)));
        }
    }

    @Override
    public Alert raiseAlert(Alert alert) throws DatabaseException {
        if (!alert.isAcknowledged() && alertDao.existsUnacknowledged(alert.getCropId(), alert.getAlertType())) {
            return alert;
        }
        Alert saved = alertDao.save(alert);
        for (AlertListener listener : listeners) {
            listener.onAlertRaised(saved);
        }
        return saved;
    }

    @Override
    public List<Alert> getAllAlerts() throws DatabaseException {
        return alertDao.findAll();
    }

    @Override
    public List<Alert> getUnacknowledgedAlerts() throws DatabaseException {
        return alertDao.findUnacknowledged();
    }

    @Override
    public List<Alert> getAlertsByCrop(int cropId) throws DatabaseException {
        return alertDao.findByCropId(cropId);
    }

    @Override
    public boolean acknowledgeAlert(int alertId) throws DatabaseException {
        return alertDao.markAcknowledged(alertId);
    }

    @Override
    public Map<AlertSeverity, Long> getUnacknowledgedCountBySeverity() throws DatabaseException {
        return alertDao.findUnacknowledged().stream()
                .collect(Collectors.groupingBy(
                        Alert::getSeverity,
                        () -> new EnumMap<>(AlertSeverity.class),
                        Collectors.counting()));
    }

    @Override
    public void addListener(AlertListener listener) {
        if (listener != null) {
            listeners.addIfAbsent(listener);
        }
    }

    @Override
    public void removeListener(AlertListener listener) {
        listeners.remove(listener);
    }
}
