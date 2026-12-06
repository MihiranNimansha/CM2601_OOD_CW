package model;

import exceptions.InvalidInputException;

// The condition of the animal that needs rescue.
public enum AnimalCondition {
    INJURED, TRAPPED, DISPLACED, ABANDONED;

    // The text used on the screen and in the CSV files
    @Override
    public String toString() {
        return name().toLowerCase();
    }

    // Turn typed or loaded text into an AnimalCondition
    public static AnimalCondition fromText(String text) {
        if (text != null) {
            for (AnimalCondition condition : values()) {
                if (condition.toString().equals(text.trim().toLowerCase())) {
                    return condition;
                }
            }
        }
        throw new InvalidInputException("Invalid condition: " + text
                + " (use injured, trapped, displaced or abandoned)");
    }
}
