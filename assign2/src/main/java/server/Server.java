package server;

import javax.net.ssl.*;
import java.io.*;
import java.security.*;
import java.net.Socket;

public class Server {
    public static void main(String[] args) {
        try {
            // 1. Load keystore
            KeyStore ks = KeyStore.getInstance("JKS");
            ks.load(new FileInputStream("../../../server.jks"), "password".toCharArray());

            // 2. Initialize KeyManagerFactory
            KeyManagerFactory kmf = KeyManagerFactory.getInstance("SunX509");
            kmf.init(ks, "password".toCharArray());

            // 3. Create SSL context
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(kmf.getKeyManagers(), null, null);

            // 4. Create server socket factory
            SSLServerSocketFactory ssf = sslContext.getServerSocketFactory();

            // 5. Create server socket
            try (SSLServerSocket serverSocket = (SSLServerSocket) ssf.createServerSocket(8080)) {
                System.out.println("SSL Server started on port 8080");
                RoomManager roomManager = new RoomManager();

                // Shutdown hook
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
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}