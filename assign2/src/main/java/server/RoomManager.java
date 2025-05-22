package server;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class RoomManager {
    private final Map<String, ChatRoom> rooms = new HashMap<>();
    private final ReentrantLock lock = new ReentrantLock();
    private static final String PERSISTENCE_DIR = "room_data";

    public RoomManager() {
        loadRooms(); // Load existing rooms on startup
    }

    public void saveRooms() {
        lock.lock();
        try {
            File dir = new File(PERSISTENCE_DIR);
            if (!dir.exists()) dir.mkdirs();

            // Save each room's message history
            for (Map.Entry<String, ChatRoom> entry : rooms.entrySet()) {
                String roomName = entry.getKey();
                List<String> history = entry.getValue().getMessageHistory();
                
                try (PrintWriter writer = new PrintWriter(PERSISTENCE_DIR + "/" + sanitize(roomName) + ".room")) {
                    for (String message : history) {
                        writer.println(message);
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Failed to save rooms: " + e.getMessage());
        } finally {
            lock.unlock();
        }
    }

    private void loadRooms() {
        lock.lock();
        try {
            File dir = new File(PERSISTENCE_DIR);
            if (!dir.exists()) return;

            for (File file : dir.listFiles()) {
                if (file.getName().endsWith(".room")) {
                    String roomName = desanitize(file.getName().replace(".room", ""));
                    ChatRoom room = new ChatRoom();
                    
                    try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            room.addMessage(line);
                        }
                    }
                    
                    rooms.put(roomName, room);
                }
            }
        } catch (IOException e) {
            System.err.println("Failed to load rooms: " + e.getMessage());
        } finally {
            lock.unlock();
        }
    }

    private String sanitize(String roomName) {
        return Base64.getEncoder().encodeToString(roomName.getBytes());
    }

    private String desanitize(String encoded) {
        return new String(Base64.getDecoder().decode(encoded));
    }

    public boolean joinRoom(String roomName, ClientHandler client) {
        lock.lock();
        try {
            ChatRoom room = rooms.get(roomName);
            if (room == null) return false;
            
            // Leave current room if different
            if (client.getCurrentRoom() != null && 
                !client.getCurrentRoom().equals(roomName)) {
                leaveRoom(client.getCurrentRoom(), client);
            }
            
            // Update session
            if (client.getCurrentToken() != null) {
                UserAuthenticator.updateSessionRoom(
                    client.getCurrentToken(), 
                    roomName
                );
            }
            
            client.setCurrentRoom(roomName);
            return room.addClient(client);
        } finally {
            lock.unlock();
        }
    }

    public void broadcastMessage(String roomName, String message) {
        lock.lock();
        try {
            ChatRoom room = rooms.get(roomName);
            if (room != null) {
                room.addMessage(message);  // Store message
                room.broadcast(message);  // Broadcast to clients
                saveRoomToFile(roomName); // Save the updated room immediately
            }
        } finally {
            lock.unlock();
        }
    }

    public boolean leaveRoom(String roomName, ClientHandler client) {
        lock.lock();
        try {
            ChatRoom room = rooms.get(roomName);
            return room != null && room.removeClient(client);
        } finally {
            lock.unlock();
        }
    }

    public String getUserRoom(ClientHandler client) {
        lock.lock();
        try {
            for (Map.Entry<String, ChatRoom> entry : rooms.entrySet()) {
                if (entry.getValue().hasClient(client)) {
                    return entry.getKey();
                }
            }
            return null;
        } finally {
            lock.unlock();
        }
    }

    public List<String> getRoomNames() {
        lock.lock();
        try {
            return new ArrayList<>(rooms.keySet());
        } finally {
            lock.unlock();
        }
    }

    public boolean deleteRoom(String roomName, String requester) {
        lock.lock();
        try {
            ChatRoom room = rooms.get(roomName);
            if (room == null) return false;
            
            // Authorization check
            if (!room.getOwner().equals(requester)) {
                return false;
            }
            
            // Remove all clients
            Set<ClientHandler> clients = new HashSet<>(room.getClients());
            for (ClientHandler client : clients) {
                client.sendMessage("Room " + roomName + " is being deleted");
                leaveRoom(roomName, client);
                client.setCurrentRoom(null);
            }
            
            // Remove from persistence
            deleteRoomFile(roomName);
            rooms.remove(roomName);
            return true;
        } finally {
            lock.unlock();
        }
    }

    private void deleteRoomFile(String roomName) {
        File file = new File(PERSISTENCE_DIR + "/" + sanitize(roomName) + ".room");
        if (file.exists()) file.delete();
    }
    
        public boolean createRoom(String roomName, String owner) {
        lock.lock();
        try {
            if (rooms.containsKey(roomName)) return false;
            ChatRoom newRoom = new ChatRoom();
            newRoom.setOwner(owner);
            rooms.put(roomName, newRoom);
            saveRoomToFile(roomName); // Save the room immediately
            return true;
        } finally {
            lock.unlock();
        }
    }
    
    public boolean createAIRoom(String roomName, String owner, String prompt) {
        lock.lock();
        try {
            if (rooms.containsKey(roomName)) return false;
            ChatRoom newRoom = new ChatRoom();
            newRoom.setOwner(owner);
            newRoom.configureAsAIRoom(prompt);
            rooms.put(roomName, newRoom);
            saveRoomToFile(roomName); // Save the room immediately
            return true;
        } finally {
            lock.unlock();
        }
    }

    public ChatRoom getRoom(String roomName) {
        lock.lock();
        try {
            return rooms.get(roomName);
        } finally {
            lock.unlock();
        }
    }

    public boolean roomExists(String roomName) {
        lock.lock();
        try {
            return rooms.containsKey(roomName);
        } finally {
            lock.unlock();
        }
    }

    private void saveRoomToFile(String roomName) {
        ChatRoom room = rooms.get(roomName);
        if (room == null) return;
    
        try (PrintWriter writer = new PrintWriter(PERSISTENCE_DIR + "/" + sanitize(roomName) + ".room")) {
            for (String message : room.getMessageHistory()) {
                writer.println(message);
            }
        } catch (IOException e) {
            System.err.println("Failed to save room " + roomName + ": " + e.getMessage());
        }
    }

    // In RoomManager.java, update the handleDisconnection method:
    public void handleDisconnection(ClientHandler client) {
        lock.lock();
        try {
            // Don't remove from rooms immediately, keep reference
            // Just mark as disconnected in the ChatRoom if needed
            for (ChatRoom room : rooms.values()) {
                if (room.hasClient(client)) {
                    System.out.println("[SERVER] Client " + client.getCurrentUser() + 
                        " disconnected but maintaining room state");
                }
            }
        } finally {
            lock.unlock();
        }
    }
}