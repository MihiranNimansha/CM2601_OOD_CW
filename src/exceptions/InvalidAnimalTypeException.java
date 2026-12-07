package exceptions;

// The animal type (or condition) is not one the system knows
public class InvalidAnimalTypeException extends RescueException {

    public InvalidAnimalTypeException(String message) {
        super(message);
    }
}
