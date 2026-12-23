package interfaces;

import exceptions.LoginException;


// Shared contract for setting and resetting account passwords
public interface Password {

    void setPassword(String id, char[] password) throws LoginException;

    void resetPassword(String id, char[] current, char[] replacement) throws LoginException;

}
