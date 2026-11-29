package com.urbanfarming.service;

import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.IrrigationRecord;

import java.util.List;
import java.util.Optional;

/**
 * Service contract for computing irrigation recommendations and logging watering events.
 */
public interface IrrigationService {

    Optional<IrrigationRecord> evaluateIrrigationNeed(int cropId) throws DatabaseException;

    IrrigationRecord recordIrrigation(IrrigationRecord record) throws DatabaseException;

    boolean markIrrigationCompleted(int recordId) throws DatabaseException;

    List<IrrigationRecord> getIrrigationHistory(int cropId) throws DatabaseException;

    List<IrrigationRecord> getAllIrrigationRecords() throws DatabaseException;
}
