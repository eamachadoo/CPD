package server;

import java.io.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.locks.ReentrantLock;

public class UserAuthenticator {
    private static final Properties userDatabase = new Properties();
    private static final ReentrantLock lock = new ReentrantLock();
    private static final String PERSISTENCE_DIR = "user_data";
    private static final String PERSISTENCE_FILE = "users.properties";
    private static final Map<String, SessionData> activeSessions = new HashMap<>();
    private static final long TOKEN_EXPIRATION_MS = 24 * 60 * 60 * 1000; // 1 minute
    private static final long RECONNECT_TIMEOUT_MS = 30 * 1000; // 30 seconds
    private static final String SESSIONS_FILE = "user_data/sessions.properties";

    static {
        loadUsers(); // Load users on startup
        loadSessions(); // Load active sessions on startup
    }

    public static class SessionData {
        public final String username;
        public long expiryTime;
        public String currentRoom;
        public long firstReconnectAttemptTime = -1; // Track when reconnect attempts started
        
        public SessionData(String username) {
            this.username = username;
            this.expiryTime = System.currentTimeMillis() + TOKEN_EXPIRATION_MS;
        }
        
        public boolean isExpired() {
            return System.currentTimeMillis() > expiryTime;
        }
        
        public boolean isReconnectWindowExpired() {
            if (firstReconnectAttemptTime == -1) {
                return false;
            }
            return (System.currentTimeMillis() - firstReconnectAttemptTime) > RECONNECT_TIMEOUT_MS;
        }
    }

    public static String generateToken(String username) {
        lock.lock();
        try {
            String token = UUID.randomUUID().toString();
            activeSessions.put(token, new SessionData(username));
            saveSessions(); // Save sessions to disk
            System.out.println("Generated token: " + token + " for user: " + username); // Debug log
            return token;
        } finally {
            lock.unlock();
        }
    }
    
    public static void updateSessionRoom(String token, String roomName) {
        lock.lock();
        try {
            SessionData session = activeSessions.get(token);
            if (session != null) {
                session.currentRoom = roomName;
                saveSessions(); // Save sessions to disk
            }
        } finally {
            lock.unlock();
        }
    }

    public static SessionData validateToken(String token) {
        lock.lock();
        try {
            System.out.println("Validating token: " + token);
            SessionData session = activeSessions.get(token);
            if (session == null) {
                System.out.println("Token not found");
                return null;
            }
            
            // Check if reconnect window has expired
            if (session.isReconnectWindowExpired()) {
                activeSessions.remove(token);
                System.out.println("Reconnect window expired");
                return null;
            }
            
            // Remove if expired
            if (session.isExpired()) {
                activeSessions.remove(token);
                System.out.println("Token expired and removed");
                return null;
            }
            
            // Refresh expiration time on successful validation
            session.expiryTime = System.currentTimeMillis() + TOKEN_EXPIRATION_MS;
            
            // Mark first reconnect attempt time if not already set
            if (session.firstReconnectAttemptTime == -1) {
                session.firstReconnectAttemptTime = System.currentTimeMillis();
            }
            
            return session;
        } finally {
            lock.unlock();
        }
    }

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

    public static void cleanupExpiredSessions() {
        lock.lock();
        try {
            activeSessions.entrySet().removeIf(entry -> entry.getValue().isExpired());
        } finally {
            lock.unlock();
        }
    }

    private static void saveSessions() {
        lock.lock();
        try (OutputStream output = new FileOutputStream(SESSIONS_FILE)) {
            Properties sessionData = new Properties();
            for (Map.Entry<String, SessionData> entry : activeSessions.entrySet()) {
                String token = entry.getKey();
                SessionData session = entry.getValue();
                sessionData.setProperty(token, session.username + "," + session.expiryTime + "," + (session.currentRoom != null ? session.currentRoom : ""));
            }
            sessionData.store(output, "Active Sessions");
        } catch (IOException e) {
            System.err.println("Failed to save sessions: " + e.getMessage());
        } finally {
            lock.unlock();
        }
    }

    private static void loadSessions() {
        lock.lock();
        try {
            File file = new File(SESSIONS_FILE);
            if (!file.exists()) {
                System.out.println("No sessions file found");
                return;
            }
            
            try (InputStream input = new FileInputStream(file)) {
                Properties sessionData = new Properties();
                sessionData.load(input);
                for (String token : sessionData.stringPropertyNames()) {
                    String[] parts = sessionData.getProperty(token).split(",", 3);
                    if (parts.length >= 2) {
                        String username = parts[0];
                        long expiryTime = Long.parseLong(parts[1]);
                        String currentRoom = parts.length == 3 ? parts[2] : null;
                        
                        // Only load if not expired
                        if (expiryTime > System.currentTimeMillis()) {
                            SessionData session = new SessionData(username);
                            session.expiryTime = expiryTime;
                            session.currentRoom = currentRoom;
                            activeSessions.put(token, session);
                        }
                    }
                }
            } catch (Exception e) {
                System.err.println("Failed to load sessions: " + e.getMessage());
            }
        } finally {
            lock.unlock();
        }
    }
}