package server;

import java.util.HashMap;
import java.util.Map;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;


public class UserAuthenticator {
    private static final Map<String, String> userDatabase = new HashMap<>();

    static {
        // Store HASHED versions of test passwords
        userDatabase.put("alice", hashPassword("password123"));
        userDatabase.put("bob", hashPassword("securepass"));
    }

    public static boolean register(String username, String password) {
        if (userDatabase.containsKey(username)) {
            return false;
        }
        userDatabase.put(username, hashPassword(password));
        return true;
    }

    public static boolean validate(String username, String password) {
        String storedHash = userDatabase.get(username);
        return storedHash != null && storedHash.equals(hashPassword(password));
    }

    private static String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hashedBytes = md.digest(password.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : hashedBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Hashing failed", e);
        }
    }
}