package server;

import java.util.HashMap;
import java.util.Map;

public class UserAuthenticator {
    // In-memory user store (replace with database/persistent storage later)
    private static final Map<String, String> userDatabase = new HashMap<>();

    static {
        // Initialize with some test users
        userDatabase.put("alice", "password123");
        userDatabase.put("bob", "securepass");
    }

    public static boolean register(String username, String password) {
        if (userDatabase.containsKey(username)) {
            return false; // Username taken
        }
        userDatabase.put(username, password);
        return true;
    }

    // In UserAuthenticator.java - add password hashing
    public static boolean validate(String username, String password) {
        String storedHash = userDatabase.get(username);
        return storedHash != null && 
            storedHash.equals(hashPassword(password));
    }

    private static String hashPassword(String password) {
        // Implement SHA-256 or bcrypt hashing
        // For simplicity, we'll just return the password itself
        // In a real application, use a secure hashing algorithm
        return password; // Placeholder

    }

}