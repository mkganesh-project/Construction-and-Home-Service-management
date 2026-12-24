package com.homexa.exception;

/**
 * Thrown when a requested entity does not exist in the persistence store.
 */
public class ResourceNotFoundException extends HomexaException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    @Override
    public String getErrorCode() {
        return "RESOURCE_NOT_FOUND";
    }
}
