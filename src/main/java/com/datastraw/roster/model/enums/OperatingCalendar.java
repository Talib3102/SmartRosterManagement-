package com.datastraw.roster.model.enums;

public enum OperatingCalendar {
    ALWAYS_365("365 Days (Incl. Sundays & Holidays)"),
    DAILY_NO_HOLIDAYS("Daily (Public Holidays Off)"),
    MON_TO_SAT_NO_HOLIDAYS("Mon–Sat (Sundays & Holidays Off)"),
    MON_TO_FRI_NO_HOLIDAYS("Mon–Fri (Weekends & Holidays Off)");

    private final String label;

    OperatingCalendar(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
