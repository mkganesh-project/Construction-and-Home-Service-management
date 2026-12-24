package com.homexa.enums;

/**
 * Status of a customer's construction quotation request.
 */
public enum QuotationRequestStatus {
    OPEN("Open"),
    QUOTED("Quoted"),
    AWARDED("Awarded"),
    CLOSED("Closed");

    private final String displayName;

    QuotationRequestStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
