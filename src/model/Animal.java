package model;

// The animal that needs rescue
public class Animal {

    private AnimalType animalType;
    private AnimalCondition condition;

    public Animal(AnimalType animalType, AnimalCondition condition) {
        this.animalType = animalType;
        this.condition = condition;
    }

    public AnimalType getAnimalType() {
        return animalType;
    }

    public AnimalCondition getCondition() {
        return condition;
    }

    // True if this animal belongs to the given category
    public boolean matchesCategory(AnimalType category) {
        return animalType == category;
    }
}
