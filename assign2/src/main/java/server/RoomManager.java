package server;

import java.util.concurrent.locks.ReentrantLock;

public class RoomManager {
    private final ReentrantLock lock = new ReentrantLock();

    public void joinRoom(String roomName, ClientHandler client) {
        lock.lock();
        try {
            // TODO: Implement room joining logic
            System.out.println("Client joined room: " + roomName);
        } finally {
            lock.unlock();
        }
    }
}