package com.datastraw.roster.model.enums;

public enum DayStatus {
    WORKING("W", "Working"),
    WEEKLY_OFF("WO", "Weekly Off"),
    PUBLIC_HOLIDAY("PH", "Public Holiday"),
    PLANNED_LEAVE("PL", "Planned Leave"),
    COMP_OFF("CO", "Comp-Off"),
    SICK_LEAVE("SL", "Sick Leave"),
    UNAVAILABLE("UA", "Unavailable");

    private final String shortCode;
    private final String label;

    DayStatus(String shortCode, String label) {
        this.shortCode = shortCode;
        this.label = label;
    }

    public String getShortCode() {
        return shortCode;
    }

    public String getLabel() {
        return label;
    }

    public boolean isAvailableForWork() {
        return this == WORKING;
    }
}
