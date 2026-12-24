package com.homexa.exception;

/**
 * Thrown when a user attempts to access or mutate another user's protected resource.
 */
public class UnauthorizedActionException extends HomexaException {

    public UnauthorizedActionException(String message) {
        super(message);
    }

    @Override
    public String getErrorCode() {
        return "UNAUTHORIZED_ACTION";
    }
}
