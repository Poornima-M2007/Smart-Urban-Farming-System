package com.urbanfarming.dao;

import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.Crop;

import java.util.Optional;

/**
 * Data access contract for {@link Crop} entities.
 */
public interface CropDao extends GenericDao<Crop, Integer> {

    Optional<Crop> findByName(String name) throws DatabaseException;
}
