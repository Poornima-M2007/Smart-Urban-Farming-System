package com.urbanfarming.database;

import com.urbanfarming.exceptions.DatabaseException;

import java.sql.Connection;

/**
 * Abstraction for obtaining JDBC connections.
 */
public interface ConnectionProvider {

    Connection getConnection() throws DatabaseException;
}
