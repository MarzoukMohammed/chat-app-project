package Server;

import chatApp.messages.AbstractMessage;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.Serial;
import java.io.Serializable;
import java.net.Socket;
import java.util.UUID;

public class Client  implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String id;
    private String username;



    public Client(String _username){
        id = UUID.randomUUID().toString();
        username = _username;
    }




    /* getter and setters */

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }
    public void setUsername(String username) {
        this.username = username;
    }
}
