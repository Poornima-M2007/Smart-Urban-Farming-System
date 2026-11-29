package com.urbanfarming.exceptions;

/**
 * Checked exception thrown when a database connection, configuration,
 * or JDBC query operation fails.
 */
public class DatabaseException extends Exception {

    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
