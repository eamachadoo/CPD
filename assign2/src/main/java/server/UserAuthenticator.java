package server;

import java.io.*;
import java.util.Properties;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.locks.ReentrantLock;

public class UserAuthenticator {
    private static final Properties userDatabase = new Properties();
    private static final ReentrantLock lock = new ReentrantLock();
    private static final String PERSISTENCE_DIR = "user_data";
    private static final String PERSISTENCE_FILE = "users.properties";

    static {
        loadUsers(); // Load users on startup
    }

    // Load users from file
    private static void loadUsers() {
        lock.lock();
        try {
            File dir = new File(PERSISTENCE_DIR);
            if (!dir.exists()) dir.mkdirs();

            File file = new File(PERSISTENCE_DIR, PERSISTENCE_FILE);
            if (file.exists()) {
                try (InputStream input = new FileInputStream(file)) {
                    userDatabase.load(input);
                } catch (IOException e) {
                    System.err.println("Failed to load users: " + e.getMessage());
                }
            }
        } finally {
            lock.unlock();
        }
    }

    // Save users to file
    private static void saveUsers() {
        lock.lock();
        try {
            try (OutputStream output = new FileOutputStream(new File(PERSISTENCE_DIR, PERSISTENCE_FILE))) {
                userDatabase.store(output, "User Credentials");
            }
        } catch (IOException e) {
            System.err.println("Failed to save users: " + e.getMessage());
        } finally {
            lock.unlock();
        }
    }

        private static String hashPassword(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hashedBytes = md.digest((salt + password).getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : hashedBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Hashing failed", e);
        }
    }
    
    // Generate a random salt for each user
    private static String generateSalt() {
        byte[] salt = new byte[16];
        new java.security.SecureRandom().nextBytes(salt);
        StringBuilder sb = new StringBuilder();
        for (byte b : salt) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
    
    // Update the register method to store the salt
    public static boolean register(String username, String password) {
        lock.lock();
        try {
            if (userDatabase.containsKey(username)) return false;
    
            String salt = generateSalt();
            String hashedPassword = hashPassword(password, salt);
            userDatabase.setProperty(username, salt + ":" + hashedPassword);
            saveUsers(); // Persist to file
            return true;
        } finally {
            lock.unlock();
        }
    }
    
    // Update the validate method to use the stored salt
    public static boolean validate(String username, String password) {
        String storedValue = userDatabase.getProperty(username);
        if (storedValue == null) return false;
    
        String[] parts = storedValue.split(":");
        if (parts.length != 2) return false;
    
        String salt = parts[0];
        String storedHash = parts[1];
        return storedHash.equals(hashPassword(password, salt));
    }
}