package exceptions;


// Thrown on wrong credentials, short passwords, or 5-attempt account lockout
public class LoginException extends HospitalException {

    private static final long serialVersionUID = 1L;


    public LoginException(String message) {
        super(message);
    }
}
