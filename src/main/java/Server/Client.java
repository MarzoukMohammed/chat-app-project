package Server;

import chatApp.messages.AbstractMessage;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.net.Socket;

public class Client  implements Serializable {
    private String id;
    private String username;
    private Socket socket;
    private ObjectOutputStream outputStream;

    private static Integer lastAssignedId = 0;


    public Client(Socket _socket){
        lastAssignedId++;
        id = lastAssignedId.toString();
        socket = _socket;
        setOutputStream(socket);
    }

    public Client(String _username, Socket _socket){
        lastAssignedId++;
        id = lastAssignedId.toString();
        socket = _socket;
        username = _username;
        setOutputStream(socket);
    }

    private void setOutputStream(Socket socket) {
        try{
            this.outputStream = new ObjectOutputStream(socket.getOutputStream());
        }catch (Exception e){
            e.printStackTrace();
        }
    }

    public void sendMessage(AbstractMessage message){
        try {
            outputStream.writeObject(message);
        } catch (IOException e ){
            e.printStackTrace();
        }
    }




    /* to get builder pattern */
    public Client username(String _username){
        username = _username;
        return this;
    }

    public Client socket(Socket _socket){
        socket = _socket;
        setOutputStream(socket);
        return this;
    }

    /* getter and setters */

    public String getId() {
        return id;
    }
    public void setId(String id) {
        this.id = id;
    }

    public Socket getSocket() {
        return socket;
    }
    public void setSocket(Socket socket) {
        setOutputStream(socket);
        this.socket = socket;
    }

    public String getUsername() {
        return username;
    }
    public void setUsername(String username) {
        this.username = username;
    }
}
