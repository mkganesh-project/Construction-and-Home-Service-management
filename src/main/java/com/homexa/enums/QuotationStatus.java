package com.homexa.enums;

/**
 * Status of an individual contractor quotation submitted for a request.
 */
public enum QuotationStatus {
    SUBMITTED("Submitted"),
    ACCEPTED("Accepted"),
    REJECTED("Rejected");

    private final String displayName;

    QuotationStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
