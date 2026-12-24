package com.homexa.enums;

/**
 * Defines application security roles for role-based access control.
 */
public enum Role {
    CUSTOMER("Customer"),
    PROVIDER("Service Provider"),
    ADMIN("Administrator");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
