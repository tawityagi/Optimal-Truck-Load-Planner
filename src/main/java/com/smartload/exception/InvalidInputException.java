package com.smartload.exception;

/**
 * Exception thrown when input validation fails.
 * This is a checked exception that indicates the request cannot be processed
 * due to invalid or malformed input data.
 */
public class InvalidInputException extends RuntimeException {
    
    public InvalidInputException(String message) {
        super(message);
    }
    
    public InvalidInputException(String message, Throwable cause) {
        super(message, cause);
    }
}
