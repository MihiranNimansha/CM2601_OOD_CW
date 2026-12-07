package exceptions;

// The team does not have the equipment the incident needs
public class MissingEquipmentException extends RescueException {

    public MissingEquipmentException(String message) {
        super(message);
    }
}
