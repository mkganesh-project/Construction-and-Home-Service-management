package com.homexa.exception;

/**
 * Abstract base exception for domain and business rule violations in Homexa.
 */
public abstract class HomexaException extends RuntimeException {

    protected HomexaException(String message) {
        super(message);
    }

    protected HomexaException(String message, Throwable cause) {
        super(message, cause);
    }

    public abstract String getErrorCode();
}
