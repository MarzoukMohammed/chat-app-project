package Client;

import java.io.IOException;
import java.net.*;

public class ServerDiscovery {

    private static final int UDP_PORT = 5001;
    private static final String REQUEST = "CHAT_SERVER_DISCOVERY";
    private static final String RESPONSE = "CHAT_SERVER_FOUND:";

    public static InetSocketAddress findServer() {

        try (DatagramSocket socket = new DatagramSocket()) {

            socket.setBroadcast(true);
            socket.setSoTimeout(5000); // 5 seconds

            // Send discovery request
            byte[] requestData = REQUEST.getBytes();

            DatagramPacket request = new DatagramPacket(
                    requestData,
                    requestData.length,
                    InetAddress.getByName("255.255.255.255"),
                    UDP_PORT
            );

            socket.send(request);

            System.out.println("Searching for chat server...");
            // TODO: searching interface

            // Wait for response
            byte[] buffer = new byte[1024];

            DatagramPacket response = new DatagramPacket(
                    buffer,
                    buffer.length
            );

            socket.receive(response);

            String message = new String(
                    response.getData(),
                    0,
                    response.getLength()
            );

            if (message.startsWith(RESPONSE)) {

                int tcpPort = Integer.parseInt(
                        message.substring(RESPONSE.length())
                );

                InetAddress serverIP = response.getAddress();

                System.out.println("Server found: " + serverIP);
                // TODO: found interface

                return new InetSocketAddress(serverIP, tcpPort);
            }

        } catch (SocketTimeoutException e) {
            System.out.println("No server found!");
            // TODO: not found interface
        } catch (IOException | NumberFormatException e) {
            e.printStackTrace();
        }

        return null;
    }
}