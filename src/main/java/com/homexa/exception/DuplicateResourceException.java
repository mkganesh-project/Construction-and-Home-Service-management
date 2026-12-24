package com.homexa.exception;

/**
 * Thrown when attempting to create a resource with an already registered unique key.
 */
public class DuplicateResourceException extends HomexaException {

    public DuplicateResourceException(String message) {
        super(message);
    }

    @Override
    public String getErrorCode() {
        return "DUPLICATE_RESOURCE";
    }
}
