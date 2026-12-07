package exceptions;

// The priority score or level is not valid.
public class InvalidPriorityException extends RescueException {

    public InvalidPriorityException(String message) {
        super(message);
    }
}
