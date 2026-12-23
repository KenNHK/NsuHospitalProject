package exceptions;


// Thrown when admitting a patient to a full or under-maintenance room
public class RoomUnavailableException extends HospitalException {

    private static final long serialVersionUID = 1L;


    public RoomUnavailableException(String message) {
        super(message);
    }
}
