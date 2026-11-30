package Server;


import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class Server {

    private static final int TCP_PORT = 8080;

    public static void main(String[] args) {

        try (ServerSocket serverSocket = new ServerSocket(TCP_PORT)) {

            // Start UDP discovery
            DiscoveryListener discovery = new DiscoveryListener();
            Thread discoveryThread = new Thread(discovery);
            discoveryThread.setDaemon(true);
            discoveryThread.start();

            System.out.println("Server started on port " + TCP_PORT);

            // Accept clients
            while (true) {

                Socket socket = serverSocket.accept();

                ServerThread serverThread = new ServerThread(socket);
                serverThread.start();
            }

        } catch (IOException e) {
            System.out.println("Server stopped: " + e.getMessage());
        }
    }
}