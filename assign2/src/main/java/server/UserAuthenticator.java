package server;

import java.io.*;
import java.util.Properties;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.locks.ReentrantLock;

public class UserAuthenticator {
    private static final Properties userDatabase = new Properties();
    private static final ReentrantLock lock = new ReentrantLock();
    private static final String PERSISTENCE_DIR = "../../../user_data";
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

    public static boolean register(String username, String password) {
        lock.lock();
        try {
            if (userDatabase.containsKey(username)) return false;
            
            String hashedPassword = hashPassword(password);
            userDatabase.setProperty(username, hashedPassword);
            saveUsers(); // Persist to file
            return true;
        } finally {
            lock.unlock();
        }
    }

    public static boolean validate(String username, String password) {
        String storedHash = userDatabase.getProperty(username);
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