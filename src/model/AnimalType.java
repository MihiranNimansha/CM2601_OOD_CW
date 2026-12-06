package model;

import java.util.ArrayList;
import java.util.List;

import exceptions.InvalidAnimalTypeException;

// The kinds of animal the system accepts.
public enum AnimalType {
    BIRD, REPTILE, MAMMAL, AMPHIBIAN;

    // The text used on the screen and in the CSV files
    @Override
    public String toString() {
        return name().toLowerCase();
    }

    // Turn typed or loaded text into an AnimalType
    public static AnimalType fromText(String text) {
        if (text != null) {
            for (AnimalType type : values()) {
                if (type.toString().equals(text.trim().toLowerCase())) {
                    return type;
                }
            }
        }
        throw new InvalidAnimalTypeException("Invalid animal type: " + text
                + " (use bird, reptile, mammal or amphibian)");
    }

    // Turn a list of texts into a list of AnimalType
    public static List<AnimalType> fromTexts(List<String> texts) {
        List<AnimalType> types = new ArrayList<AnimalType>();
        for (String text : texts) {
            types.add(fromText(text));
        }
        return types;
    }
}
