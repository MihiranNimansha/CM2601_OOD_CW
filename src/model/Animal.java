package model;

import exceptions.InvalidAnimalTypeException;
import exceptions.InvalidInputException;

// The animal that needs rescue
public class Animal {

    // The animal types and conditions the system accepts
    private static final String[] VALID_TYPES = {"bird", "reptile", "mammal", "amphibian"};
    private static final String[] VALID_CONDITIONS = {"injured", "trapped", "displaced", "abandoned"};

    private String animalType;
    private String condition;

    public Animal(String animalType, String condition) {
        // check the animal type
        if (!isValidType(animalType)) {
            throw new InvalidAnimalTypeException("Invalid animal type: " + animalType
                    + " (use bird, reptile, mammal or amphibian)");
        }
        // check the condition
        if (condition == null || !contains(VALID_CONDITIONS, condition.trim().toLowerCase())) {
            throw new InvalidInputException("Invalid condition: " + condition
                    + " (use injured, trapped, displaced or abandoned)");
        }
        this.animalType = animalType.trim().toLowerCase();
        this.condition = condition.trim().toLowerCase();
    }

    // Used by other classes (for example RescueTeam) to check a type
    public static boolean isValidType(String type) {
        return type != null && contains(VALID_TYPES, type.trim().toLowerCase());
    }

    private static boolean contains(String[] values, String value) {
        for (String item : values) {
            if (item.equals(value)) {
                return true;
            }
        }
        return false;
    }

    public String getAnimalType() {
        return animalType;
    }

    public String getCondition() {
        return condition;
    }

    // True if this animal belongs to the given category (for example "bird")
    public boolean matchesCategory(String category) {
        return category != null && animalType.equalsIgnoreCase(category.trim());
    }
}
