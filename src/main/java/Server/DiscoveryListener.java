package Server;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;

public class DiscoveryListener implements Runnable, AutoCloseable {

    public static final int UDP_PORT = 5001;
    public static final int TCP_PORT = 8080;

    private volatile boolean running = true;
    private DatagramSocket socket;

    @Override
    public void run() {

        try (DatagramSocket serverSocket = new DatagramSocket(UDP_PORT)) {

            socket = serverSocket;
            System.out.println("Discovery listener started on port " + UDP_PORT);

            while (running) {

                byte[] buffer = new byte[1024];

                DatagramPacket request =
                        new DatagramPacket(buffer, buffer.length);

                serverSocket.receive(request);

                String message = new String(
                        request.getData(),
                        0,
                        request.getLength()
                );

                if (message.equals("CHAT_SERVER_DISCOVERY")) {

                    String response = "CHAT_SERVER_FOUND:" + TCP_PORT;

                    byte[] responseData = response.getBytes();

                    DatagramPacket responsePacket = new DatagramPacket(
                            responseData,
                            responseData.length,
                            request.getAddress(),
                            request.getPort()
                    );

                    serverSocket.send(responsePacket);

                    System.out.println(
                            "Discovery request received from "
                                    + request.getAddress()
                    );
                }
            }

        } catch (IOException e) {
            if (running) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public void close() {
        running = false;

        if (socket != null) {
            socket.close();
        }
    }
}
