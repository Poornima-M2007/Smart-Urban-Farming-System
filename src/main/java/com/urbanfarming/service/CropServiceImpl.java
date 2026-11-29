package com.urbanfarming.service;

import com.urbanfarming.dao.CropDao;
import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.Crop;
import com.urbanfarming.utils.ValidationUtils;

import java.util.List;
import java.util.Optional;

/**
 * Default implementation of {@link CropService}.
 */
public class CropServiceImpl implements CropService {

    private final CropDao cropDao;

    public CropServiceImpl(CropDao cropDao) {
        this.cropDao = cropDao;
    }

    @Override
    public Crop addCrop(Crop crop) throws DatabaseException {
        ValidationUtils.validateCrop(crop);
        return cropDao.save(crop);
    }

    @Override
    public Optional<Crop> getCropById(int id) throws DatabaseException {
        return cropDao.findById(id);
    }

    @Override
    public List<Crop> getAllCrops() throws DatabaseException {
        return cropDao.findAll();
    }

    @Override
    public boolean updateCrop(Crop crop) throws DatabaseException {
        ValidationUtils.validateCrop(crop);
        if (crop.getId() <= 0) {
            throw new IllegalArgumentException("Crop ID must be positive when updating.");
        }
        return cropDao.update(crop);
    }

    @Override
    public boolean removeCrop(int id) throws DatabaseException {
        return cropDao.deleteById(id);
    }
}
