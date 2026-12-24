package com.homexa.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Lifecycle states of a home service booking, including valid state transitions.
 */
public enum BookingStatus {
    PENDING("Pending"),
    CONFIRMED("Confirmed"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    REJECTED("Rejected"),
    CANCELLED("Cancelled");

    private final String displayName;

    BookingStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean canTransitionTo(BookingStatus target) {
        return switch (this) {
            case PENDING -> EnumSet.of(CONFIRMED, REJECTED, CANCELLED).contains(target);
            case CONFIRMED -> EnumSet.of(IN_PROGRESS, CANCELLED).contains(target);
            case IN_PROGRESS -> EnumSet.of(COMPLETED).contains(target);
            case COMPLETED, REJECTED, CANCELLED -> false;
        };
    }

    public Set<BookingStatus> allowedNextStates() {
        return switch (this) {
            case PENDING -> EnumSet.of(CONFIRMED, REJECTED, CANCELLED);
            case CONFIRMED -> EnumSet.of(IN_PROGRESS, CANCELLED);
            case IN_PROGRESS -> EnumSet.of(COMPLETED);
            case COMPLETED, REJECTED, CANCELLED -> EnumSet.noneOf(BookingStatus.class);
        };
    }
}
