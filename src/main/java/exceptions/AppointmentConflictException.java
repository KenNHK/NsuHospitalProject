package exceptions;


// Thrown when an appointment slot is in the past, inactive, or overlapping
public class AppointmentConflictException extends HospitalException {

    private static final long serialVersionUID = 1L;


    public AppointmentConflictException(String message) {
        super(message);
    }
}
