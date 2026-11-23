package Server;

import chatApp.messages.AbstractMessage;

import java.io.*;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ServerThread extends Thread{

    // TODO: change to client object
    private Socket  socket;
    private Client client;

    private static final Map<String, ClientConnection> clients = new ConcurrentHashMap<>();

    public ServerThread(Socket _socket){
        socket = _socket;
    }

    public void broadCastMessage(AbstractMessage message){
        for(ClientConnection client : clients.values()){
            client.sendMessage(message);
        }
    }

    @Override
    public void run() {
        try (ObjectInputStream in = new ObjectInputStream(
                socket.getInputStream())) {
            Object obj = in.readObject();

            if (obj instanceof String _clientUsername) {
                client = new Client(_clientUsername);
                ClientConnection clientConnection = new ClientConnection(
                        client,
                        socket
                );
                clients.put(clientConnection.getClient().getId(), clientConnection);
            }

            while (true) {

                obj = in.readObject();

                if (obj instanceof AbstractMessage message) {

                    System.out.println( message.getSender() + ": " + message );
                    broadCastMessage(message);
                    // todo: spread the message

                }
            }

        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Client disconnected.");
            e.printStackTrace();
        }finally {
            clients.remove(client.getId());
        }
    }
}
