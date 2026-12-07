package exceptions;

// The team cannot take another incident right now
public class TeamUnavailableException extends RescueException {

    public TeamUnavailableException(String message) {
        super(message);
    }
}
