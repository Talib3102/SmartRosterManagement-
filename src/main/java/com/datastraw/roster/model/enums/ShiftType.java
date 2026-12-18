package com.datastraw.roster.model.enums;

public enum ShiftType {
    MORNING("Morning (7 AM – 4 PM)"),
    DAY("Day (9 AM – 6 PM)"),
    EVENING("Evening (1 PM – 10 PM)"),
    ROTATIONAL("Rotational");

    private final String label;

    ShiftType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isIncompatibleWith(ShiftType other) {
        if (this == ROTATIONAL || other == ROTATIONAL || this == other) {
            return false;
        }
        return (this == MORNING && other == EVENING) || (this == EVENING && other == MORNING);
    }
}
