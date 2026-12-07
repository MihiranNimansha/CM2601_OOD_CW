package exceptions;

// The team information is not valid.
public class InvalidTeamException extends RescueException {

    public InvalidTeamException(String message) {
        super(message);
    }
}
