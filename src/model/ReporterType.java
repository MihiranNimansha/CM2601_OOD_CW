package model;

import exceptions.InvalidInputException;

// Who is reporting: a member of the public or a staff member
public enum ReporterType {
    PUBLIC, STAFF;

    // The text used on the screen
    @Override
    public String toString() {
        return name().toLowerCase();
    }

    // Turn typed text into a ReporterType
    public static ReporterType fromText(String text) {
        if (text != null) {
            for (ReporterType type : values()) {
                if (type.toString().equals(text.trim().toLowerCase())) {
                    return type;
                }
            }
        }
        throw new InvalidInputException("Reporter type must be public or staff");
    }
}
