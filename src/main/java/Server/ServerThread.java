package Server;

import chatApp.messages.AbstractMessage;

import java.io.*;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ServerThread extends Thread{

    // TODO: change to client object
    private Socket  socket;

    private static final Map<String, Client> clients = new ConcurrentHashMap<>();

    public ServerThread(Socket _socket){
        socket = _socket;
    }

    public void broadCastMessage(AbstractMessage message){
        for(Client client : clients.values()){
            client.sendMessage(message);
        }
    }

    @Override
    public void run() {
        try (ObjectInputStream in = new ObjectInputStream(
                socket.getInputStream())) {
            Object obj = in.readObject();

            if (obj instanceof String clientUsername) {
                Client client = new Client((String) clientUsername, socket);
                clients.put(client.getId(), client);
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
        }
    }
}
