package client;

import java.io.*;
import java.util.Scanner;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

import common.Protocol;

public class Client {
    public static void main(String[] args) {
        System.setProperty("javax.net.ssl.trustStore", "client_truststore.jks");
        System.setProperty("javax.net.ssl.trustStorePassword", "password");
        
        try (SSLSocket socket = (SSLSocket) 
            SSLSocketFactory.getDefault().createSocket("localhost", 8080);
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            Scanner scanner = new Scanner(System.in)) {

            System.out.println("Connected to server. Type commands to interact.");

            // Start a thread to listen for server messages
            new Thread(() -> {
                try {
                    String response;
                    while ((response = in.readLine()) != null) {                        
                        if (response.equals(Protocol.AUTH_SUCCESS)) {
                            System.out.println("SUCCESS: Authenticated");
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
                } catch (IOException e) {
                    System.err.println("Connection to server lost");
                }
            }).start();

            // Main loop for user input
            // In Client.java, modify the input loop:
            while (true) {
                String input = scanner.nextLine();
                
                // Replace the auth handling block with:
                if (input.startsWith("AUTH ")) {
                    String[] parts = input.split(" ", 3); // Split into max 3 parts
                    if (parts.length == 3) {
                        // Send as space-separated (no pipe delimiter)
                        out.println(input); // Send "AUTH alice password123" as-is
                        continue;
                    }
                }
                if (input.startsWith("REGISTER ")) {
                    String[] parts = input.split(" ", 3); // Split into max 3 parts
                    if (parts.length == 3) {
                        // Send as space-separated (no pipe delimiter)
                        out.println(input); // Send "REGISTER alice password123" as-is
                        continue;
                    }
                }
                if (input.startsWith("CREATE ")) {
                    out.println(Protocol.CREATE_ROOM + " " + input.substring(7));
                    continue;
                }
                if (input.startsWith("JOIN ")) {
                    out.println(Protocol.JOIN_ROOM + " " + input.substring(5));
                    continue;
                }
                if (input.startsWith("MSG ")) {
                    // Split into 3 parts: MSG, room, and the rest is message
                    String[] parts = input.split(" ", 3); // Split into max 3 parts
                    if (parts.length == 3) {
                        out.println(Protocol.SEND_MSG + " " + parts[1] + " " + parts[2]);
                    } else {
                        System.out.println("Usage: MSG <room> <message>");
                    }
                    continue;
                }
                if (input.equalsIgnoreCase("WHEREAMI")) {
                    out.println(Protocol.WHEREAMI);
                    continue;
                }
                if (input.equalsIgnoreCase("LOGOUT")) {
                    out.println(Protocol.LOGOUT);
                    continue;
                }
                if (input.equalsIgnoreCase("LIST")) {
                    out.println(Protocol.LIST_ROOMS);
                    continue;
                }
                if (input.startsWith("DELETE ")) {
                    String roomName = input.substring(7);
                    out.println(Protocol.DELETE_ROOM + " " + roomName);
                    continue;
                }
                if (input.equalsIgnoreCase("LEAVE")) {
                    out.println(Protocol.LEAVE_ROOM);
                    continue;
                }
                
                // Default case (for other commands)
                out.println(input);
            }
        } catch (IOException e) {
            System.err.println("Connection failed");
        }
    }
}
