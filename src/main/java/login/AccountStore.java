package login;

import exceptions.LoginException;
import interfaces.Password;

import java.io.Serializable;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/*
 * Password hash storage and 5-attempt login lockout tracker.
 * Plain-text passwords are never saved. Each password gets a random
 * 16-byte salt and is hashed with PBKDF2-HMAC-SHA256 (600,000 rounds).
 *
 * The failed login counter lists are marked transient so they live
 * only in RAM. Restarting the app or having an admin reset a password
 * automatically clears any temporary lockout.
 */
public final class AccountStore implements Password, Serializable {

    private static final long serialVersionUID = 1L;
    public static final int MAX_LOGIN_ATTEMPTS = 5;
    public static final int MIN_PASSWORD_LENGTH = 8;

    // Saved salt and password hash pair
    private static class Entry implements Serializable {
        private static final long serialVersionUID = 1L;
        private final byte[] salt;
        private final byte[] hash;

        Entry(byte[] salt, byte[] hash) {
            this.salt = salt;
            this.hash = hash;
        }

        byte[] getSalt() {
            return salt;
        }

        byte[] getHash() {
            return hash;
        }
    }


    private final HashMap<String, Entry> entries = new HashMap<String, Entry>();

    // In-memory failed login counter
    private transient ArrayList<String> failedIds;
    private transient ArrayList<Integer> failedCounts;


    // Failed login tracking

    private void ensureTracker() {
        if (failedIds == null) {
            failedIds = new ArrayList<String>();
        }

        if (failedCounts == null) {
            failedCounts = new ArrayList<Integer>();
        }
    }


    private int indexOfTracker(String id) {
        ensureTracker();
        for (int i = 0; i < failedIds.size(); i++) {
            if (failedIds.get(i).equals(id)) {
                return i;
            }
        }

        return -1;
    }


    public int getFailedAttempts(String id) {
        int index = indexOfTracker(id);
        if (index < 0) {
            return 0;
        }

        return failedCounts.get(index).intValue();
    }


    private void recordFailure(String id) {
        int index = indexOfTracker(id);
        if (index < 0) {
            failedIds.add(id);
            failedCounts.add(Integer.valueOf(1));
        } else {
            failedCounts.set(index, Integer.valueOf(failedCounts.get(index).intValue() + 1));
        }
    }


    private void clearFailures(String id) {
        int index = indexOfTracker(id);
        if (index >= 0) {
            failedIds.remove(index);
            failedCounts.remove(index);
        }
    }


    // Password hashing helpers

    private static byte[] derive(char[] password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, 600_000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Password hashing unavailable", e);
        } finally {
            spec.clearPassword();
        }
    }


    private static Entry create(char[] password) throws LoginException {
        if (password == null || password.length < MIN_PASSWORD_LENGTH) {
            throw new LoginException("Use at least eight characters");
        }

        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);

        return new Entry(salt, derive(password, salt));
    }


    // Account password operations

    @Override
    public void setPassword(String id, char[] password) throws LoginException {
        if (entries.containsKey(id)) {
            throw new LoginException("Account already exists");
        }

        entries.put(id, create(password));
        clearFailures(id);
    }


    public void verify(String id, char[] password) throws LoginException {
        Entry entry = entries.get(id);
        if (entry == null) {
            throw new LoginException("Invalid ID or password");
        }

        // Lockout check
        if (getFailedAttempts(id) >= MAX_LOGIN_ATTEMPTS) {
            throw new LoginException("Account locked after " + MAX_LOGIN_ATTEMPTS
                    + " failed attempts. Ask an administrator to reset your password or restart the app.");
        }

        if (password == null || !MessageDigest.isEqual(entry.getHash(), derive(password, entry.getSalt()))) {
            recordFailure(id);
            int remaining = MAX_LOGIN_ATTEMPTS - getFailedAttempts(id);

            if (remaining <= 0) {
                throw new LoginException("Account locked after " + MAX_LOGIN_ATTEMPTS
                        + " failed attempts. Ask an administrator to reset your password or restart the app.");
            }

            throw new LoginException("Invalid ID or password (" + remaining + " attempts left)");
        }

        clearFailures(id);
    }


    public void replacePassword(String id, char[] replacement) throws LoginException {
        if (!entries.containsKey(id)) {
            throw new LoginException("Account not found");
        }

        entries.put(id, create(replacement));
        clearFailures(id);
    }


    @Override
    public void resetPassword(String id, char[] current, char[] replacement) throws LoginException {
        verify(id, current);
        entries.put(id, create(replacement));
        clearFailures(id);
    }


    // Request-to-staff password transfer
    public void activate(String request, String id) throws LoginException {
        if (!entries.containsKey(request) || entries.containsKey(id)) {
            throw new LoginException("Account cannot be activated");
        }

        entries.put(id, entries.remove(request));
        clearFailures(request);
        clearFailures(id);
    }
}
