package com.smartload.exception;

/**
 * Custom exception for optimization-related errors.
 * Used to provide more context about what went wrong during the optimization process.
 */
public class OptimizationException extends RuntimeException {
    
    public OptimizationException(String message) {
        super(message);
    }
    
    public OptimizationException(String message, Throwable cause) {
        super(message, cause);
    }
}
