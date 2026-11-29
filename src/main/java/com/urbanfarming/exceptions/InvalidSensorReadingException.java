package com.urbanfarming.exceptions;

/**
 * Checked exception thrown when a sensor reading contains missing, NaN,
 * or physically out-of-range measurements.
 */
public class InvalidSensorReadingException extends Exception {

    public InvalidSensorReadingException(String message) {
        super(message);
    }

    public InvalidSensorReadingException(String message, Throwable cause) {
        super(message, cause);
    }
}
