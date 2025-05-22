package client;

import java.io.*;
import java.util.Scanner;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

import common.Protocol;

public class Client {
    private String authToken;
    private boolean shouldReconnect = true;
    private SSLSocket socket;
    private PrintWriter out;
    private BufferedReader in;
    private volatile boolean isReconnecting = false;
    private final int MAX_RECONNECT_ATTEMPTS = 3;


    public static void main(String[] args) {
        new Client().run();
    }

    public void run() {
        System.setProperty("javax.net.ssl.trustStore", "client_truststore.jks");
        System.setProperty("javax.net.ssl.trustStorePassword", "password");
        
        connectToServer();

        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                String input = scanner.nextLine();
                handleUserInput(input);
            }
        } catch (Exception e) {
            System.err.println("Error in input handling: " + e.getMessage());
        } finally {
            shouldReconnect = false;
            closeResources();
        }
    }

    private void connectToServer() {
        try {
            socket = (SSLSocket) SSLSocketFactory.getDefault().createSocket("localhost", 8080);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            System.out.println("Connected to server. Type commands to interact.");

            // Start a thread to listen for server messages
            new Thread(() -> {
                try {
                    String response;
                    while (shouldReconnect && (response = in.readLine()) != null) {
                        // Special handling for reconnect responses
                        if (response.equals(Protocol.RECONNECT_SUCCESS)) {
                            continue; // Already handled in reconnect()
                        }
                        handleServerResponse(response);
                    }
                    
                    if (shouldReconnect && !isReconnecting) {
                        System.err.println("Connection to server lost");
                        reconnect();
                    }
                } catch (IOException e) {
                    if (shouldReconnect && !isReconnecting) {
                        System.err.println("Connection to server lost");
                        reconnect();
                    }
                }
            }).start();

        } catch (IOException e) {
            System.err.println("Initial connection failed: " + e.getMessage());
        }
    }

    // In Client.java, update the reconnect() method:
    private void reconnect() {
        if (isReconnecting) return;
        
        isReconnecting = true;
        int attempts = 0;
        boolean success = false;
        final long RECONNECT_TIMEOUT_MS = 30000; // 30 seconds timeout
        long reconnectStartTime = System.currentTimeMillis();
        
        try {
            while (shouldReconnect && !success && 
                (System.currentTimeMillis() - reconnectStartTime) < RECONNECT_TIMEOUT_MS) {
                
                attempts++;
                System.out.println("Reconnection attempt " + attempts);
                
                try {
                    closeResources();
                    Thread.sleep(2000); // Fixed delay between attempts
                    connectToServer();
                    
                    if (authToken != null) {
                        out.println(Protocol.RECONNECT + " " + authToken);
                        
                        // Wait for response with timeout
                        long startTime = System.currentTimeMillis();
                        while (System.currentTimeMillis() - startTime < 5000) {
                            if (in.ready()) {
                                String response = in.readLine();
                                if (response == null) break;
                                
                                if (Protocol.RECONNECT_SUCCESS.equals(response)) {
                                    System.out.println("Reconnected successfully!");
                                    success = true;
                                    break;
                                } else if (Protocol.RECONNECT_FAILED.equals(response) || 
                                        Protocol.TOKEN_EXPIRED.equals(response)) {
                                    System.out.println("Reconnect failed - token may be invalid");
                                    authToken = null; // Clear invalid token
                                    break;
                                }
                            }
                            Thread.sleep(100);
                        }
                    }
                } catch (Exception e) {
                    System.err.println("Reconnection attempt failed: " + e.getMessage());
                }
            }
            
            if (!success) {
                System.err.println("Reconnection timeout reached (30 seconds)");
                authToken = null; // Force fresh authentication
                if (shouldReconnect) {
                    System.out.println("Please authenticate again");
                }
            }
        } finally {
            isReconnecting = false;
        }
    }

    private void handleServerResponse(String response) {
        if (response.startsWith(Protocol.AUTH_SUCCESS)) {
            String[] parts = response.split(" ", 2);
            if (parts.length == 2) {
                authToken = parts[1];
                System.out.println("SUCCESS: Authenticated. Token saved." + authToken);
            }
        }
        else if (response.equals(Protocol.AUTH_FAILED)) {
            System.out.println("ERROR: Authentication failed");
        }
        else if (response.equals(Protocol.REGISTER_SUCCESS)) {
            System.out.println("SUCCESS: Registered");
        }
        else if (response.equals(Protocol.REGISTER_FAILED)) {
            System.out.println("ERROR: Registration failed");
        }
        else if (response.startsWith(Protocol.CURRENT_ROOM)) {
            String room = response.substring(Protocol.CURRENT_ROOM.length()).trim();
            System.out.println("You are in room: " + room);
        }
        else if (response.equals(Protocol.LOGOUT_SUCCESS)) {
            System.out.println("SUCCESS: Logged out");
        }
        else if (response.startsWith(Protocol.ROOM_LIST)) {
            String rooms = response.substring(Protocol.ROOM_LIST.length()).trim();
            System.out.println("Available rooms: " + rooms.replace(",", ", "));
        }
        else if (response.equals(Protocol.ROOM_LEFT)) {
            System.out.println("SUCCESS: Left the room");
        }
        else if (response.contains("[Bot]")) {
            System.out.println("\u001B[36m" + response + "\u001B[0m"); // Cyan
        } 
        else if (response.startsWith("[")) {  // Regular chat messages
            System.out.println(response); 
        } 
        else if (response.startsWith(Protocol.AI_ERROR)) {
            System.out.println("\u001B[31mAI Error: " + 
                response.substring(Protocol.AI_ERROR.length()) + "\u001B[0m");
        }
        else {
            System.out.println("SERVER: " + response);  // Other system messages
        }
    }

    private void handleUserInput(String input) {
        try {
            ensureConnection();
            if (input.startsWith("AUTH ")) {
                String[] parts = input.split(" ", 3);
                if (parts.length == 3) {
                    out.println(input);
                    return;
                }
            }
            if (input.startsWith("REGISTER ")) {
                String[] parts = input.split(" ", 3); // Split into max 3 parts
                if (parts.length == 3) {
                    // Send as space-separated (no pipe delimiter)
                    out.println(input); // Send "REGISTER alice password123" as-is
                    return;
                }
            }
            if (input.startsWith("CREATE ")) {
                out.println(Protocol.CREATE_ROOM + " " + input.substring(7));
                return;
            }
            if (input.startsWith("JOIN ")) {
                out.println(Protocol.JOIN_ROOM + " " + input.substring(5));
                return;
            }
            if (input.startsWith("MSG ")) {
                // Split into 3 parts: MSG, room, and the rest is message
                String[] parts = input.split(" ", 3); // Split into max 3 parts
                if (parts.length == 3) {
                    out.println(Protocol.SEND_MSG + " " + parts[1] + " " + parts[2]);
                } else {
                    System.out.println("Usage: MSG <room> <message>");
                }
                return;
            }
            if (input.equalsIgnoreCase("WHEREAMI")) {
                out.println(Protocol.WHEREAMI);
                return;
            }
            if (input.equalsIgnoreCase("LOGOUT")) {
                out.println(Protocol.LOGOUT);
                return;
            }
            if (input.equalsIgnoreCase("LIST")) {
                out.println(Protocol.LIST_ROOMS);
                return;
            }
            if (input.startsWith("DELETE ")) {
                String roomName = input.substring(7);
                out.println(Protocol.DELETE_ROOM + " " + roomName);
                return;
            }
            if (input.equalsIgnoreCase("LEAVE")) {
                out.println(Protocol.LEAVE_ROOM);
                return;
            }
        } catch (IOException e) {
            System.err.println("Not connected to server: " + e.getMessage());
            return;
        }
        
        // Default case (for other commands)
        out.println(input);
    }

    private void closeResources() {
        try {
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            System.err.println("Error closing resources: " + e.getMessage());
        }
    }

    private synchronized boolean isConnected() {
        return socket != null && !socket.isClosed() && socket.isConnected();
    }
    
    private synchronized void ensureConnection() throws IOException {
        if (!isConnected()) {
            throw new IOException("Not connected to server");
        }
    }

    // public static void main(String[] args) {
        
    //     System.setProperty("javax.net.ssl.trustStore", "client_truststore.jks");
    //     System.setProperty("javax.net.ssl.trustStorePassword", "password");
        
    //     try (SSLSocket socket = (SSLSocket) 
    //         SSLSocketFactory.getDefault().createSocket("localhost", 8080);
    //         PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
    //         BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
    //         Scanner scanner = new Scanner(System.in)) {

    //         System.out.println("Connected to server. Type commands to interact.");

    //         // Start a thread to listen for server messages
    //         new Thread(() -> {
    //             try {
    //                 String response;
    //                 while ((response = in.readLine()) != null) {                        
    //                     if (response.startsWith(Protocol.AUTH_SUCCESS)) {
    //                         String[] parts = response.split(" ", 2);
    //                         if (parts.length == 2) {
    //                             authToken = parts[1];
    //                             System.out.println("SUCCESS: Authenticated. Token saved.");
    //                         }
    //                     } 
    //                     else if (response.equals(Protocol.AUTH_FAILED)) {
    //                         System.out.println("ERROR: Authentication failed");
    //                     }
    //                     else if (response.equals(Protocol.REGISTER_SUCCESS)) {
    //                         System.out.println("SUCCESS: Registered");
    //                     }
    //                     else if (response.equals(Protocol.REGISTER_FAILED)) {
    //                         System.out.println("ERROR: Registration failed");
    //                     }
    //                     else if (response.startsWith(Protocol.CURRENT_ROOM)) {
    //                         String room = response.substring(Protocol.CURRENT_ROOM.length()).trim();
    //                         System.out.println("You are in room: " + room);
    //                     }
    //                     else if (response.equals(Protocol.LOGOUT_SUCCESS)) {
    //                         System.out.println("SUCCESS: Logged out");
    //                     }
    //                     else if (response.startsWith(Protocol.ROOM_LIST)) {
    //                         String rooms = response.substring(Protocol.ROOM_LIST.length()).trim();
    //                         System.out.println("Available rooms: " + rooms.replace(",", ", "));
    //                     }
    //                     else if (response.equals(Protocol.ROOM_LEFT)) {
    //                         System.out.println("SUCCESS: Left the room");
    //                     }
    //                     else if (response.contains("[Bot]")) {
    //                         System.out.println("\u001B[36m" + response + "\u001B[0m"); // Cyan
    //                     } 
    //                     else if (response.startsWith("[")) {  // Regular chat messages
    //                         System.out.println(response); 
    //                     } 
    //                     else if (response.startsWith(Protocol.AI_ERROR)) {
    //                         System.out.println("\u001B[31mAI Error: " + 
    //                             response.substring(Protocol.AI_ERROR.length()) + "\u001B[0m");
    //                     }
    //                     else {
    //                         System.out.println("SERVER: " + response);  // Other system messages
    //                     }
    //                 }
    //                 if (shouldReconnect && authToken != null) {
    //                     System.out.println("Connection lost. Attempting to reconnect...");
    //                     try {
    //                         socket.close();
    //                         Thread.sleep(5000); // Wait before reconnecting
                            
    //                         // Create new connection
    //                         socket = (SSLSocket) SSLSocketFactory.getDefault()
    //                             .createSocket("localhost", 8080);
    //                         out = new PrintWriter(socket.getOutputStream(), true);
    //                         in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                            
    //                         // Attempt to reconnect with token
    //                         out.println(Protocol.RECONNECT + " " + authToken);
    //                     } catch (Exception e) {
    //                         System.err.println("Reconnection failed: " + e.getMessage());
    //                     }
    //                 }
    //             } catch (IOException e) {
    //                 System.err.println("Connection to server lost");
    //             }
    //         }).start();

    //         // Add shutdown handler to prevent reconnection when quitting
    //         Runtime.getRuntime().addShutdownHook(new Thread(() -> {
    //             shouldReconnect = false;
    //         }));

    //         // Main loop for user input
    //         // In Client.java, modify the input loop:
    //         while (true) {
    //             String input = scanner.nextLine();
                
    //             // Replace the auth handling block with:
    //             if (input.startsWith("AUTH ")) {
    //                 String[] parts = input.split(" ", 3); // Split into max 3 parts
    //                 if (parts.length == 3) {
    //                     // Send as space-separated (no pipe delimiter)
    //                     out.println(input); // Send "AUTH alice password123" as-is
    //                     continue;
    //                 }
    //             }
    //             if (input.startsWith("REGISTER ")) {
    //                 String[] parts = input.split(" ", 3); // Split into max 3 parts
    //                 if (parts.length == 3) {
    //                     // Send as space-separated (no pipe delimiter)
    //                     out.println(input); // Send "REGISTER alice password123" as-is
    //                     continue;
    //                 }
    //             }
    //             if (input.startsWith("CREATE ")) {
    //                 out.println(Protocol.CREATE_ROOM + " " + input.substring(7));
    //                 continue;
    //             }
    //             if (input.startsWith("JOIN ")) {
    //                 out.println(Protocol.JOIN_ROOM + " " + input.substring(5));
    //                 continue;
    //             }
    //             if (input.startsWith("MSG ")) {
    //                 // Split into 3 parts: MSG, room, and the rest is message
    //                 String[] parts = input.split(" ", 3); // Split into max 3 parts
    //                 if (parts.length == 3) {
    //                     out.println(Protocol.SEND_MSG + " " + parts[1] + " " + parts[2]);
    //                 } else {
    //                     System.out.println("Usage: MSG <room> <message>");
    //                 }
    //                 continue;
    //             }
    //             if (input.equalsIgnoreCase("WHEREAMI")) {
    //                 out.println(Protocol.WHEREAMI);
    //                 continue;
    //             }
    //             if (input.equalsIgnoreCase("LOGOUT")) {
    //                 out.println(Protocol.LOGOUT);
    //                 continue;
    //             }
    //             if (input.equalsIgnoreCase("LIST")) {
    //                 out.println(Protocol.LIST_ROOMS);
    //                 continue;
    //             }
    //             if (input.startsWith("DELETE ")) {
    //                 String roomName = input.substring(7);
    //                 out.println(Protocol.DELETE_ROOM + " " + roomName);
    //                 continue;
    //             }
    //             if (input.equalsIgnoreCase("LEAVE")) {
    //                 out.println(Protocol.LEAVE_ROOM);
    //                 continue;
    //             }
                
    //             // Default case (for other commands)
    //             out.println(input);
    //         }
    //     } catch (IOException e) {
    //         System.err.println("Connection failed");
    //     }
    // }
}
