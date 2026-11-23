package Server;

import chatApp.messages.AbstractMessage;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class ClientConnection {
    private final Client client;
    private final Socket socket;
    private final ObjectOutputStream out;

    public ClientConnection(Client client, Socket socket) {
        try {
            this.client = client;
            this.socket = socket;
            this.out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
        } catch (IOException e ){
            e.printStackTrace();
            throw new RuntimeException();
        }
    }

    public synchronized void sendMessage(AbstractMessage message) {
        try {
            out.writeObject(message);
            out.flush();
            out.reset();
        } catch (IOException e ){
            e.printStackTrace();
        }
    }

    public Client getClient() { return client; }
    public Socket getSocket() { return socket; }
}
