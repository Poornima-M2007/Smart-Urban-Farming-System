package com.urbanfarming.dao;

import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.BaseEntity;

import java.util.List;
import java.util.Optional;

/**
 * Generic Data Access Object (DAO) contract providing standard CRUD operations.
 *
 * @param <T>  entity type extending {@link BaseEntity}
 * @param <ID> primary key type
 */
public interface GenericDao<T extends BaseEntity, ID> {

    T save(T entity) throws DatabaseException;

    Optional<T> findById(ID id) throws DatabaseException;

    List<T> findAll() throws DatabaseException;

    boolean update(T entity) throws DatabaseException;

    boolean deleteById(ID id) throws DatabaseException;
}
