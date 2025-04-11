package server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class Server {
    public static void main(String[] args) {
        try (ServerSocket serverSocket = new ServerSocket(8080)) {
            RoomManager roomManager = new RoomManager();
            System.out.println("Server started on port 8080");

            // Add shutdown hook to save rooms
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("Saving room data...");
                roomManager.saveRooms();
            }));

            while (true) {
                Socket clientSocket = serverSocket.accept();
                Thread.startVirtualThread(() -> {
                    new ClientHandler(clientSocket, roomManager).run();
                });
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}