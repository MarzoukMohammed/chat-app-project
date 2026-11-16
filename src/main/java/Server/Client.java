package Server;

import java.net.Socket;

public class Client {
    private int id;
    private String username;
    private Socket socket;
    private static int lastAssignedId = 0;

    public Client(){
        lastAssignedId++;
        id = lastAssignedId;
    }

    public Client(String _username, Socket _socket){
        lastAssignedId++;
        id = lastAssignedId;
        socket = _socket;
        username = _username;
    }


    /* to get builder pattern */
    public Client username(String _username){
        username = _username;
        return this;
    }

    public Client socket(Socket _socket){
        socket = _socket;
        return this;
    }

    /* getter and setters */

    public int getId() {
        return id;
    }
    public void setId(int id) {
        this.id = id;
    }

    public Socket getSocket() {
        return socket;
    }
    public void setSocket(Socket socket) {
        this.socket = socket;
    }

    public String getUsername() {
        return username;
    }
    public void setUsername(String username) {
        this.username = username;
    }
}
