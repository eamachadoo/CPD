package server;

import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class RoomManager {
    private final Map<String, Set<ClientHandler>> rooms = new HashMap<>();
    private final ReentrantLock lock = new ReentrantLock();

    public boolean createRoom(String roomName) {
        lock.lock();
        try {
            if (rooms.containsKey(roomName)) return false;
            rooms.put(roomName, new HashSet<>());
            return true;
        } finally {
            lock.unlock();
        }
    }

    public boolean joinRoom(String roomName, ClientHandler client) {
        lock.lock();
        try {
            if (!rooms.containsKey(roomName)) return false;
            return rooms.get(roomName).add(client);
        } finally {
            lock.unlock();
        }
    }

    public void broadcastMessage(String roomName, String message) {
        lock.lock();
        try {
            if (rooms.containsKey(roomName)) {
                rooms.get(roomName).forEach(client -> 
                    client.sendMessage(message));
            }
        } finally {
            lock.unlock();
        }
    }

    public boolean leaveRoom(String roomName, ClientHandler client) {
        lock.lock();
        try {
            if (!rooms.containsKey(roomName)) return false;
            return rooms.get(roomName).remove(client);
        } finally {
            lock.unlock();
        }
    }

    public String getUserRoom(ClientHandler client) {
        lock.lock();
        try {
            for (Map.Entry<String, Set<ClientHandler>> entry : rooms.entrySet()) {
                if (entry.getValue().contains(client)) {
                    return entry.getKey();
                }
            }
            return null;
        } finally {
            lock.unlock();
        }
    }
}