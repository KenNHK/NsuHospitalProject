package exceptions;


// Thrown on invalid payment amounts, duplicate payment IDs, or locked paid bills
public class InvalidPaymentException extends HospitalException {

    private static final long serialVersionUID = 1L;


    public InvalidPaymentException(String message) {
        super(message);
    }
}
