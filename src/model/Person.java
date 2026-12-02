package model;

import exceptions.InvalidInputException;

// Parent class for all people in the system (abstract, so we cannot create a Person directly)
public abstract class Person {

    private String name;
    private String contactNumber;

    protected Person(String name, String contactNumber) {
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidInputException("Name cannot be empty");
        }
        if (contactNumber == null || contactNumber.trim().isEmpty()) {
            throw new InvalidInputException("Contact number cannot be empty");
        }
        this.name = name.trim();
        this.contactNumber = contactNumber.trim();
    }

    public String getName() {
        return name;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    // Each child class gives its own role (polymorphism)
    public abstract String getRole();

    public void displayDetails() {
        System.out.println(getRole() + ": " + name + " (" + contactNumber + ")");
    }
}
