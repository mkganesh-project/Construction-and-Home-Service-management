package com.homexa.enums;

/**
 * Categorizes notifications delivered to platform users.
 */
public enum NotificationType {
    BOOKING("Booking"),
    QUOTATION("Quotation"),
    PROJECT("Project"),
    INVOICE("GST Invoice"),
    SYSTEM("System");

    private final String displayName;

    NotificationType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
