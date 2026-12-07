package exceptions;

// General input problem (bad number, wrong yes/no, missing contact and so on)
public class InvalidInputException extends RescueException {

    public InvalidInputException(String message) {
        super(message);
    }
}
