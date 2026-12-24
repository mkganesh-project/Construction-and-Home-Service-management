package com.homexa.exception;

/**
 * Thrown when a provider already has an active booking in the selected date and time slot.
 */
public class BookingConflictException extends HomexaException {

    public BookingConflictException(String message) {
        super(message);
    }

    @Override
    public String getErrorCode() {
        return "BOOKING_CONFLICT";
    }
}
