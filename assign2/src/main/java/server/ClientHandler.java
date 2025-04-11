package server;

import java.io.*;
import java.net.Socket;
import java.util.List;

import common.Protocol; 

public class ClientHandler implements Runnable {
    private final Socket clientSocket;
    private final RoomManager roomManager;
    private PrintWriter out;
    private BufferedReader in;
    private String currentUser;
    private String currentRoom;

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
        if (command.startsWith(Protocol.AUTH)) {
            handleAuth(command);
            return;
        }
        if (command.startsWith(Protocol.REGISTER)) {
            handleRegister(command);
            return;
        }
        
        // Require authentication for other commands
        if (currentUser == null) {
            out.println("ERROR: Not authenticated");
            return;
        }
        
        // Handle room commands
        if (command.startsWith(Protocol.CREATE_ROOM) || 
            command.startsWith(Protocol.JOIN_ROOM) ||
            command.startsWith(Protocol.SEND_MSG) ||
            command.startsWith(Protocol.WHEREAMI) ||
            command.startsWith(Protocol.LIST_ROOMS) ||
            command.startsWith(Protocol.DELETE_ROOM) ||
            command.startsWith(Protocol.LEAVE_ROOM)) { // Add this line
            handleRoomCommands(command);
        }
        if (command.equals(Protocol.LOGOUT)) {
            handleLogout();
            return;
        }
    }

    private void handleAuth(String authCommand) {
        try {
            String[] parts = authCommand.split(Protocol.DELIMITER, 3);
            if (parts.length == 3) {
                boolean isValid = UserAuthenticator.validate(parts[1], parts[2]);
                if (isValid) {
                    this.currentUser = parts[1]; // Store authenticated username
                    out.println(Protocol.AUTH_SUCCESS);
                } else {
                    out.println(Protocol.AUTH_FAILED);
                }
                return;
            }
        } catch (Exception e) {
            System.err.println("[SERVER] Auth error: " + e.getMessage());
        }
        out.println(Protocol.AUTH_FAILED);
    }

    private void handleRegister(String registerCommand) {
        try {
            String[] parts = registerCommand.split(Protocol.DELIMITER, 3);
            
            if (parts.length == 3) {
                boolean isRegistered = UserAuthenticator.register(parts[1], parts[2]);
                String response = isRegistered ? Protocol.REGISTER_SUCCESS : Protocol.REGISTER_FAILED;
                
                out.println(response);
                return;
            }
        } catch (Exception e) {
            System.err.println("[SERVER] Register error: " + e.getMessage());
        }
        
        out.println(Protocol.REGISTER_FAILED);
    }

    private void handleRoomCommands(String command) {
        String[] parts = command.split(Protocol.DELIMITER, 3);
        
        switch (parts[0]) {
            case Protocol.CREATE_ROOM:
                if (parts.length == 2) {
                    boolean created = roomManager.createRoom(parts[1], currentUser);
                    out.println(created ? Protocol.ROOM_CREATED : "ROOM_EXISTS");
                }
                break;
            case Protocol.JOIN_ROOM:
                if (parts.length == 2) {
                    boolean joined = joinRoom(parts[1]); // Use our helper method
                    out.println(joined ? Protocol.ROOM_JOINED : "NO_SUCH_ROOM");
                }
                break;
                
            case Protocol.SEND_MSG:
                if (parts.length == 3 && currentUser != null) {
                    if (parts[1].equals(currentRoom)) {
                        String timestamp = java.time.LocalTime.now()
                            .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
                        String formattedMsg = String.format(Protocol.MSG_FORMAT, 
                            currentRoom, timestamp, currentUser, parts[2]);
                        roomManager.broadcastMessage(currentRoom, formattedMsg);
                    }
                    else {
                        out.println("ERROR: You are not in room " + parts[1]);
                    }
                }
                break;
            case Protocol.WHEREAMI:
                String room = currentRoom != null ? currentRoom : "NOT_IN_ROOM";
                System.out.println("[DEBUG] WHEREAMI response: " + room);
                out.println(Protocol.CURRENT_ROOM + " " + room);
                break;
            case Protocol.LIST_ROOMS:
                List<String> roomList = roomManager.getRoomNames();
                out.println(Protocol.ROOM_LIST + " " + String.join(",", roomList));
                break;
            case Protocol.DELETE_ROOM:
                if (parts.length == 2) {
                    boolean deleted = roomManager.deleteRoom(parts[1], currentUser);
                    if (deleted) {
                        out.println(Protocol.ROOM_DELETED);
                    } else {
                        out.println(Protocol.ERROR_NOT_OWNER);
                    }
                }
                break;
            case Protocol.LEAVE_ROOM:
                if (currentRoom != null) {
                    boolean left = roomManager.leaveRoom(currentRoom, this);
                    if (left) {
                        out.println(Protocol.ROOM_LEFT);
                        currentRoom = null;
                    } else {
                        out.println(Protocol.ERROR_NOT_IN_ROOM);
                    }
                } else {
                    out.println(Protocol.ERROR_NOT_IN_ROOM);
                }
                break;
        }
    }
    
    public void sendMessage(String message) {
        out.println(message);
    }

    private boolean joinRoom(String roomName) {
        // Leave previous room first
        if (currentRoom != null) {
            roomManager.leaveRoom(currentRoom, this);
            currentRoom = null; // Clear current room
        }
        
        if (roomManager.joinRoom(roomName, this)) {
            currentRoom = roomName;
            return true;
        }
        return false;
    }

    private void handleLogout() {
        if (currentRoom != null) {
            roomManager.leaveRoom(currentRoom, this);
        }
        currentUser = null;
        currentRoom = null;
        out.println(Protocol.LOGOUT_SUCCESS);
        System.out.println("[SERVER] User logged out");
    }

    public void setCurrentRoom(String room) {
        this.currentRoom = room;
    }
}