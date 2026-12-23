package exceptions;


// Base checked exception for all custom hospital domain and login errors
public class HospitalException extends Exception {

    private static final long serialVersionUID = 1L;


    public HospitalException(String message) {
        super(message);
    }
}
