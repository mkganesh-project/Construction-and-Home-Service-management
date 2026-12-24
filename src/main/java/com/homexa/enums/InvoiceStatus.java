package com.homexa.enums;

/**
 * Payment lifecycle states for Indian GST electronic invoices.
 */
public enum InvoiceStatus {
    SENT("Sent / Unpaid"),
    PAID("Paid"),
    OVERDUE("Overdue");

    private final String displayName;

    InvoiceStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
