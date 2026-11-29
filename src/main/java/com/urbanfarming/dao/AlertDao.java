package com.urbanfarming.dao;

import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.Alert;
import com.urbanfarming.model.AlertType;

import java.util.List;

/**
 * Data access contract for {@link Alert} entities.
 */
public interface AlertDao extends GenericDao<Alert, Integer> {

    List<Alert> findByCropId(int cropId) throws DatabaseException;

    List<Alert> findUnacknowledged() throws DatabaseException;

    boolean markAcknowledged(int alertId) throws DatabaseException;

    default boolean existsUnacknowledged(int cropId, AlertType alertType) throws DatabaseException {
        return findUnacknowledged().stream()
                .anyMatch(a -> a.getCropId() == cropId && a.getAlertType() == alertType);
    }
}
