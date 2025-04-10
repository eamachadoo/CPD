package server;

import java.io.*;
import java.net.Socket;
import java.util.Arrays;

import common.Protocol; 

public class ClientHandler implements Runnable {
    private final Socket clientSocket;
    private final RoomManager roomManager;
    private PrintWriter out;
    private BufferedReader in;

    public ClientHandler(Socket socket, RoomManager roomManager) {
        this.clientSocket = socket;
        this.roomManager = roomManager;
    }

    @Override
    public void run() {
        try {
            out = new PrintWriter(clientSocket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));

            System.out.println("[SERVER] New client connected"); // Debug

            String inputLine;
            while ((inputLine = in.readLine()) != null) {
                System.out.println("[SERVER] Received: " + inputLine); // Debug
                processCommand(inputLine);
            }
        } catch (IOException e) {
            System.err.println("Client disconnected");
        } finally {
            System.out.println("[SERVER] Client handler terminated"); // Debug
        }
    }

    private void processCommand(String command) {
        System.out.println("[SERVER] Raw command: " + command);
        
        if (command.startsWith(Protocol.AUTH)) {
            handleAuth(command);
            return;
        }
        if (command.startsWith(Protocol.REGISTER)) {
            // Handle registration logic here
            System.out.println("[SERVER] Processing register: " + command);
            handleRegister(command);
            return;
        }
        // ... other commands ...
    }
    
    private void handleAuth(String authCommand) {
        try {
            System.out.println("[SERVER] Processing auth: " + authCommand);
            String[] parts = authCommand.split(" ", 3); // Split into max 3 parts
            
            if (parts.length == 3) {
                boolean isValid = UserAuthenticator.validate(parts[1], parts[2]);
                String response = isValid ? Protocol.AUTH_SUCCESS : Protocol.AUTH_FAILED;
                
                System.out.println("[SERVER] Sending: " + response);
                out.println(response);
                return;
            }
        } catch (Exception e) {
            System.err.println("[SERVER] Auth error: " + e.getMessage());
        }
        
        System.out.println("[SERVER] Invalid auth format");
        out.println(Protocol.AUTH_FAILED);
    }

    private void handleRegister(String registerCommand) {
        try {
            String[] parts = registerCommand.split(" ", 3); // Split into max 3 parts
            
            if (parts.length == 3) {
                boolean isRegistered = UserAuthenticator.register(parts[1], parts[2]);
                String response = isRegistered ? "REGISTER_SUCCESS" : "REGISTER_FAILED";
                
                System.out.println("[SERVER] Sending: " + response);
                out.println(response);
                return;
            }
        } catch (Exception e) {
            System.err.println("[SERVER] Register error: " + e.getMessage());
        }
        
        System.out.println("[SERVER] Invalid register format");
        out.println("REGISTER_FAILED");
    }
}