package com.homexa.exception;

/**
 * Thrown when an operation attempts an invalid workflow or booking status change.
 */
public class InvalidStateTransitionException extends HomexaException {

    public InvalidStateTransitionException(String message) {
        super(message);
    }

    @Override
    public String getErrorCode() {
        return "INVALID_STATE_TRANSITION";
    }
}
