package people;

import interfaces.ID;
import java.io.Serializable;
import static storage.Checks.text;

/*
 * Base person class shared by patients and all staff roles.
 * Stores common contact details and keeps simple phone and email checks
 * in one place so every subclass uses the exact same validation rules.
 */
public abstract class Person implements ID, Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;
    private String name;
    private String phoneNumber = "";
    private String address = "";
    private String email = "";


    protected Person(String id, String name) {
        this.id = text(id, "ID");
        this.name = text(name, "Name");
    }


    @Override
    public String getID() {
        return id;
    }


    public String getName() {
        return name;
    }


    public String getPhoneNumber() {
        return phoneNumber;
    }


    public String getAddress() {
        return address;
    }


    public String getEmail() {
        return email;
    }


    public void setName(String name) {
        this.name = text(name, "Name");
    }


    public void setPhoneNumber(String phone) {
        phoneNumber = checkedPhone(phone);
    }


    public void setAddress(String address) {
        this.address = text(address, "Address");
    }


    public void setEmail(String email) {
        this.email = checkedEmail(email);
    }


    // Subclass role name
    public abstract String getRole();


    @Override
    public String toString() {
        return getRole() + " " + id + " - " + name;
    }


    // Basic character type checks
    private static boolean isLetterOrDigit(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9');
    }


    private static boolean isLetter(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }


    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }


    /*
     * Phone number formatting and validation.
     * Removes spaces and dashes, allows one optional leading +,
     * and checks that the final number contains 7 to 15 digits.
     */
    public static String checkedPhone(String value) {
        String phone = text(value, "Phone");

        if (phone.charAt(0) == '+') {
            if (phone.length() < 2 || !isDigit(phone.charAt(1))) {
                throw new IllegalArgumentException("A leading + must be followed by a digit");
            }
        }

        int digits = 0;
        String result = "";

        for (int i = 0; i < phone.length(); i++) {
            char c = phone.charAt(i);
            if (isDigit(c)) {
                digits++;
                result += c;
            } else if (i == 0 && c == '+') {
                result += c;
            } else if (c != ' ' && c != '-') {
                throw new IllegalArgumentException("Use digits and an optional leading + for the phone number");
            }
        }

        if (digits < 7 || digits > 15) {
            throw new IllegalArgumentException("Phone must have 7 to 15 digits");
        }

        return result;
    }


    /*
     * Email format validation (name@example.com).
     * Checks the text character by character without regex so it is
     * easy to read: one @ symbol, non-empty local part, no double dots,
     * valid domain labels, and a letter-only ending such as .com or .org.
     */
    public static String checkedEmail(String value) {
        String email = text(value, "Email");
        String message = "Use an email like name@example.com";

        int at = email.indexOf('@');
        if (at <= 0 || at != email.lastIndexOf('@') || at == email.length() - 1) {
            throw new IllegalArgumentException(message);
        }

        String local = email.substring(0, at);
        String domain = email.substring(at + 1);

        // Local part validation (before @)
        if (!isLetterOrDigit(local.charAt(0)) || !isLetterOrDigit(local.charAt(local.length() - 1))) {
            throw new IllegalArgumentException(message);
        }

        for (int i = 0; i < local.length(); i++) {
            char c = local.charAt(i);
            if (c == '.' && i > 0 && local.charAt(i - 1) == '.') {
                throw new IllegalArgumentException(message);
            }

            if (!isLetterOrDigit(c) && c != '.' && c != '_' && c != '+' && c != '-') {
                throw new IllegalArgumentException(message);
            }
        }

        // Domain label validation (after @)
        String[] labels = domain.split("\\.", -1);
        if (labels.length < 2) {
            throw new IllegalArgumentException(message);
        }

        for (int i = 0; i < labels.length; i++) {
            String label = labels[i];
            if (label.isEmpty()) {
                throw new IllegalArgumentException(message);
            }

            if (!isLetterOrDigit(label.charAt(0)) || !isLetterOrDigit(label.charAt(label.length() - 1))) {
                throw new IllegalArgumentException(message);
            }

            for (int j = 0; j < label.length(); j++) {
                char c = label.charAt(j);
                if (!isLetterOrDigit(c) && c != '-') {
                    throw new IllegalArgumentException(message);
                }
            }
        }

        // Top-level domain check (.com, .org, etc.)
        String tld = labels[labels.length - 1];
        if (tld.length() < 2) {
            throw new IllegalArgumentException(message);
        }

        for (int i = 0; i < tld.length(); i++) {
            if (!isLetter(tld.charAt(i))) {
                throw new IllegalArgumentException(message);
            }
        }

        return email;
    }
}
