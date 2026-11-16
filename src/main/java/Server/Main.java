package Server;


import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Main {

    private static final Map<Integer, Client> clients = new ConcurrentHashMap<>() {};

    static void main() {

        try(ServerSocket serverSocket = new ServerSocket(8080)) {
            while (true){
                Socket socket = serverSocket.accept();

                ServerThread serverThread = new ServerThread(socket);
                serverThread.start();
            }
        } catch (IOException e){
            System.out.println("error : " + e.getMessage());
        }
    }
    public static Client addClient(Client _client){
        return clients.put(_client.getId(), _client);
    }
    public static Client removeClient(Client _client){
        return clients.remove(_client.getId());
    }
}
