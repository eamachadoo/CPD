package server;

import java.io.*;
import java.net.Socket;
import java.util.List;

import ai.OllamaIntegration;
import common.Protocol; 

public class ClientHandler implements Runnable {
    private final Socket clientSocket;
    private final RoomManager roomManager;
    private PrintWriter out;
    private BufferedReader in;
    private String currentUser;
    private String currentRoom;
    private String currentToken;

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
            try {
                if (currentRoom != null) {
                    leaveAndNotify(currentRoom);
                    currentRoom = null;
                }
            } catch (Exception e) {
                System.err.println("Error during cleanup: " + e.getMessage());
            }
            System.out.println("[SERVER] Client handler terminated");
        }
    }

    private void processCommand(String command) {
        System.out.println("[SERVER] Processing command: " + command); // Debug log
    
        if (command.startsWith(Protocol.AUTH)) {
            handleAuth(command);
            return;
        }
        if (command.startsWith(Protocol.REGISTER)) {
            handleRegister(command);
            return;
        }
        if (command.startsWith(Protocol.RECONNECT)) {
            handleReconnect(command);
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
            command.startsWith(Protocol.LEAVE_ROOM)) {
            handleRoomCommands(command);
            return;
        }
    
        if (command.equals(Protocol.LOGOUT)) {
            handleLogout();
            return;
        }
    
        if (command.startsWith(Protocol.CREATE_AI_ROOM)) {
            handleCreateAIRoom(command);
            return;
        }
    
        System.out.println("[SERVER] Unknown command: " + command); // Debug log
    }

    private void handleAuth(String authCommand) {
        try {
            if (this.currentUser != null) {
                out.println("ERROR: Already authenticated as " + this.currentUser);
                return;
            }
            String[] parts = authCommand.split(Protocol.DELIMITER, 3);
            if (parts.length == 3) {
                boolean isValid = UserAuthenticator.validate(parts[1], parts[2]);
                if (isValid) {
                    this.currentUser = parts[1];
                    System.out.println("[SERVER] Generating token for user: " + currentUser); // Debug log
                    this.currentToken = UserAuthenticator.generateToken(currentUser);
                    out.println(Protocol.AUTH_SUCCESS + " " + currentToken);
                    return;
                }
            }
            out.println(Protocol.AUTH_FAILED);
        } catch (Exception e) {
            System.err.println("[SERVER] Auth error: " + e.getMessage());
            out.println(Protocol.AUTH_FAILED);
        }
    }

    // In ClientHandler.java, update the handleReconnect method:
    private void handleReconnect(String reconnectCommand) {
        try {
            String[] parts = reconnectCommand.split(" ", 2);
            if (parts.length == 2) {
                UserAuthenticator.SessionData session = UserAuthenticator.validateToken(parts[1]);

                if (session == null) {
                    System.out.println("[SERVER] Invalid or expired token: " + parts[1]);
                    out.println(Protocol.RECONNECT_FAILED);
                    return;
                }

                // Clear any existing room membership
                if (this.currentRoom != null) {
                    roomManager.leaveRoom(this.currentRoom, this);
                }

                this.currentToken = parts[1];
                this.currentUser = session.username;
                this.currentRoom = session.currentRoom;

                // Rejoin room if needed
                if (currentRoom != null && roomManager.roomExists(currentRoom)) {
                    ChatRoom room = roomManager.getRoom(currentRoom);
                    room.addClient(this);
                    
                    // Send join notification
                    String joinMsg = String.format(Protocol.MSG_FORMAT,
                        currentRoom, getCurrentTimestamp(), 
                        "System", currentUser + " reconnected");
                    room.addMessage(joinMsg);
                    room.broadcast(joinMsg);
                    
                    // Send history
                    for (String message : room.getMessageHistory()) {
                        out.println(message);
                    }
                } else {
                    this.currentRoom = null; // Room no longer exists
                }

                out.println(Protocol.RECONNECT_SUCCESS);
                System.out.println("[SERVER] User " + currentUser + " reconnected");
            } else {
                out.println(Protocol.RECONNECT_FAILED);
            }
        } catch (Exception e) {
            System.err.println("[SERVER] Reconnect error: " + e.getMessage());
            out.println(Protocol.RECONNECT_FAILED);
        }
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
                    boolean joined = joinRoom(parts[1]);
                    if (joined) {
                        out.println(Protocol.ROOM_JOINED);
                        ChatRoom room = roomManager.getRoom(currentRoom);
                        if (room != null) {
                            // Add join message to history
                            String joinMsg = String.format(Protocol.MSG_FORMAT,
                                currentRoom, getCurrentTimestamp(), "System", currentUser + " joined the room");
                            room.addMessage(joinMsg);
            
                            // Broadcast to all clients except the current one
                            for (ClientHandler client : room.getClients()) {
                                if (client != this) {
                                    client.sendMessage(joinMsg);
                                }
                            }
            
                            // Send full history (including the new join message) to the current client
                            for (String message : room.getMessageHistory()) {
                                out.println(message);
                            }
                        }
                    } else {
                        out.println("NO_SUCH_ROOM");
                    }
                }
                break;
            case Protocol.SEND_MSG:
                if (parts.length == 3 && currentUser != null) {
                    if (parts[1].equals(currentRoom)) {
                        String timestamp = java.time.LocalDateTime.now()
                            .format(java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"));
                        String formattedMsg = String.format(Protocol.MSG_FORMAT,
                            currentRoom, timestamp, currentUser, parts[2]);
            
                        ChatRoom chatRoom = roomManager.getRoom(currentRoom);
                        
                        if (chatRoom != null && chatRoom.isAIRoom()) {
                            broadcastToAIRoom(chatRoom, formattedMsg);
                        } else {
                            roomManager.broadcastMessage(currentRoom, formattedMsg);
                        }
                    }
                else {
                    out.println("ERROR: You are not in room " + parts[1]);
                }
                }
                break;
            case Protocol.WHEREAMI:
                String room = currentRoom != null ? currentRoom : "NOT_IN_ROOM";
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
                    String roomName = currentRoom;
                    leaveAndNotify(roomName);
                    currentRoom = null;
                    out.println(Protocol.ROOM_LEFT);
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
        // Check if the new room exists first
        if (!roomManager.roomExists(roomName)) {
            return false;
        }
        
        // Leave current room only if new room exists
        if (currentRoom != null) {
            roomManager.leaveRoom(currentRoom, this);
        }
        
        // Join new room
        boolean joined = roomManager.joinRoom(roomName, this);
        if (joined) {
            currentRoom = roomName;
            return true;
        }
        return false; // Shouldn't happen since we checked room exists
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

    private void handleCreateAIRoom(String command) {
        String[] parts = command.split(Protocol.DELIMITER, 3);
        if (parts.length == 3) {
            String roomName = parts[1];
            String prompt = parts[2];
            boolean created = roomManager.createAIRoom(roomName, currentUser, prompt);
            out.println(created ? Protocol.ROOM_CREATED : "ROOM_EXISTS");
        }
    }

    private void broadcastToAIRoom(ChatRoom room, String userMessage) {
        // Add user message to history and broadcast
        room.addMessage(userMessage);
        room.broadcast(userMessage);

        // Prepare AI query with prompt and history
        String prompt = room.getAIPrompt();
        List<String> history = room.getMessageHistory();
        String query = String.format("%s\n\nConversation History:\n%s", 
                                prompt, String.join("\n", history));

        // Use virtual thread for async processing
        Thread.startVirtualThread(() -> {
            try {
                String aiResponse = OllamaIntegration.getAIResponse(query, "llama2");
                
                // Replace newlines with spaces to keep as one message
                aiResponse = aiResponse.replace("\n", " "); 
                
                String botMessage = String.format(Protocol.MSG_FORMAT,
                    currentRoom,
                    java.time.LocalDateTime.now().format(
                        java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")),
                    "Bot",
                    aiResponse
                );
                
                roomManager.broadcastMessage(currentRoom, botMessage);
                room.addMessage(botMessage);
            } catch (Exception e) {
                String errorMsg = Protocol.AI_ERROR + " " + e.getMessage();
                roomManager.broadcastMessage(currentRoom, errorMsg);
            }
        });
    }

    private String getCurrentTimestamp() {
        return java.time.LocalDateTime.now()
            .format(java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"));
    }
    
    private void leaveAndNotify(String roomName) {
        ChatRoom room = roomManager.getRoom(roomName);
        boolean left = roomManager.leaveRoom(roomName, this);
        if (left && room != null) {
            String leaveMsg = String.format(Protocol.MSG_FORMAT, 
                roomName, getCurrentTimestamp(), "System", currentUser + " left the room");
            room.addMessage(leaveMsg);
            room.broadcast(leaveMsg);
        }
    }

    public String getCurrentToken() {
        return currentToken;
    }

    public String getCurrentUser() {
        return currentUser;
    }

    public String getCurrentRoom() {
        return currentRoom;
    }

    
}