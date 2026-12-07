package exceptions;

// The incident has no location
public class MissingLocationException extends RescueException {

    public MissingLocationException(String message) {
        super(message);
    }
}
