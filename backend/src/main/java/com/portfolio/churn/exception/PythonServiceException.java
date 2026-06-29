package com.portfolio.churn.exception;

/**
 * Thrown when the downstream Python/FastAPI service cannot be reached or
 * returns an error. Surfaced to the client as HTTP 502/503.
 */
public class PythonServiceException extends RuntimeException {

    public PythonServiceException(String message, Throwable cause) {
        super(message, cause);
    }

    public PythonServiceException(String message) {
        super(message);
    }
}
