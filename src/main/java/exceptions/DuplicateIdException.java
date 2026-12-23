package exceptions;


// Thrown when registering or adding a record whose ID already exists
public class DuplicateIdException extends HospitalException {

    private static final long serialVersionUID = 1L;


    public DuplicateIdException(String message) {
        super(message);
    }
}
