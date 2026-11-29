package com.urbanfarming.dao;

import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.IrrigationRecord;

import java.util.List;

/**
 * Data access contract for {@link IrrigationRecord} entities.
 */
public interface IrrigationRecordDao extends GenericDao<IrrigationRecord, Integer> {

    List<IrrigationRecord> findByCropId(int cropId) throws DatabaseException;
}
