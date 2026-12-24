package com.homexa.enums;

/**
 * Supported residential construction and structural project types.
 */
public enum ConstructionType {
    NEW_HOME_CONSTRUCTION("New Home Construction"),
    HOME_RENOVATION("Home Renovation"),
    INTERIOR_DESIGNING("Interior Designing"),
    ARCHITECTURAL_PLANNING("Architectural Planning"),
    FLOORING_AND_CIVIL_WORKS("Flooring and Civil Works");

    private final String displayName;

    ConstructionType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
