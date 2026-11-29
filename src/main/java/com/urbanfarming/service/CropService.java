package com.urbanfarming.service;

import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.Crop;

import java.util.List;
import java.util.Optional;

/**
 * Service contract for crop and zone management.
 */
public interface CropService {

    Crop addCrop(Crop crop) throws DatabaseException;

    Optional<Crop> getCropById(int id) throws DatabaseException;

    List<Crop> getAllCrops() throws DatabaseException;

    boolean updateCrop(Crop crop) throws DatabaseException;

    boolean removeCrop(int id) throws DatabaseException;
}
