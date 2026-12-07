package exceptions;

// A line in a CSV file is not in the right format
public class InvalidCsvDataException extends RescueException {

    public InvalidCsvDataException(String message) {
        super(message);
    }
}
