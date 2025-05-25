package server;

import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class ChatRoom {
    private final Set<ClientHandler> clients = new HashSet<>();
    private final List<String> messageHistory = new ArrayList<>();
    private final ReentrantLock lock = new ReentrantLock();
    private String owner; // Track room creator

    public void setOwner(String username) {
        lock.lock();
        try {
            owner = username;
        } finally {
            lock.unlock();
        }
    }

    public String getOwner() {
        lock.lock();
        try {
            return owner;
        } finally {
            lock.unlock();
        }
    }

    public boolean addClient(ClientHandler client) {
        lock.lock();
        try {
            return clients.add(client);
        } finally {
            lock.unlock();
        }
    }

    public boolean removeClient(ClientHandler client) {
        lock.lock();
        try {
            return clients.remove(client);
        } finally {
            lock.unlock();
        }
    }

    public void addMessage(String message) {
        lock.lock();
        try {
            messageHistory.add(message);
        } finally {
            lock.unlock();
        }
    }

    public List<String> getMessageHistory() {
        lock.lock();
        try {
            return new ArrayList<>(messageHistory);
        } finally {
            lock.unlock();
        }
    }

    public void broadcast(String message) {
        lock.lock();
        try {
            for (ClientHandler client : clients) {
                client.sendMessage(message);
            }
        } finally {
            lock.unlock();
        }
    }

    public boolean hasClient(ClientHandler client) {
        lock.lock();
        try {
            return clients.contains(client);
        } finally {
            lock.unlock();
        }
    }

    public Set<ClientHandler> getClients() {
        lock.lock();
        try {
            return new HashSet<>(clients); // Return a copy for thread safety
        } finally {
            lock.unlock();
        }
    }

    private boolean isAIRoom = false;
    private String aiPrompt = "";

    public void configureAsAIRoom(String prompt) {
        this.isAIRoom = true;
        this.aiPrompt = prompt;
    }

    public boolean isAIRoom() {
        return isAIRoom;
    }

    public String getAIPrompt() {
        return aiPrompt;
    }
}