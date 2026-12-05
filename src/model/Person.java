package model;

import exceptions.InvalidInputException;

// Parent class for all people in the system
public abstract class Person {

    private String name;
    private String contactNumber;

    public static final int MAX_NAME_LENGTH = 50;

    protected Person(String name, String contactNumber) {
        checkName(name);
        if (contactNumber == null || contactNumber.trim().isEmpty()) {
            throw new InvalidInputException("Contact number cannot be empty");
        }
        this.name = name.trim();
        this.contactNumber = contactNumber.trim();
    }

    // A name must have letters and must not be too long
    public static void checkName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidInputException("Name cannot be empty");
        }
        if (name.trim().length() > MAX_NAME_LENGTH) {
            throw new InvalidInputException("The name is too long (maximum " + MAX_NAME_LENGTH
                    + " characters)");
        }
        if (!name.matches(".*[A-Za-z].*")) {
            throw new InvalidInputException("The name must contain letters");
        }
    }

    public String getName() {
        return name;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    // Each child class gives its own role
    public abstract String getRole();

    public void displayDetails() {
        String contact = contactNumber.equals("N/A") ? "" : " (" + contactNumber + ")";
        System.out.println(getRole() + ": " + name + contact);
    }
}
