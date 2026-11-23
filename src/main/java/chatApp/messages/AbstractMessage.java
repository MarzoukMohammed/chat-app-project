package chatApp.messages;

import Server.Client;
import javafx.scene.layout.VBox;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;


// TODO: make this contract, and mack its childs (don't forget about the call message - its different)
public abstract class AbstractMessage implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    protected Instant sentAt;
    protected String sender;
    protected Client client;

    public AbstractMessage(Instant _sent_at, Client _client){
        sentAt = _sent_at;
        client = _client;
    }

    public String getSender() {
        return client.getUsername();
    }

    public Client getClient() {
        return client;
    }

    public abstract VBox getMessage(Client viewer);

    @Override
    public abstract String toString();
}
