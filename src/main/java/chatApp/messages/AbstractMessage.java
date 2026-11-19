package chatApp.messages;

import Server.Client;
import javafx.scene.layout.VBox;

import java.io.Serializable;
import java.security.Timestamp;
import java.time.Instant;


// TODO: make this contract, and mack its childs (don't forget about the call message - its different)
public abstract class AbstractMessage implements Serializable {

    protected Instant sent_at;
    protected String sender;
    protected Client client;

    public AbstractMessage(Instant _sent_at, String _sender){
        sent_at = _sent_at;
        sender = _sender;
    }
    public AbstractMessage(Instant _sent_at, Client _client){
        sent_at = _sent_at;
        client = _client;
    }

    public String getSender() {
        return sender;
    }

    public abstract VBox getMessage();

    @Override
    public abstract String toString();
}
