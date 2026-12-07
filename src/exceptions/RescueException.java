package exceptions;

// Base class for all errors in this system.
// It extends IllegalArgumentException
public class RescueException extends IllegalArgumentException {

    public RescueException(String message) {
        super(message);
    }
}
