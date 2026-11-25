package chatApp.messages;

import java.io.Serial;
import java.time.Instant;

import Server.Client;
import javafx.scene.layout.VBox;

public class CallMessage extends AbstractMessage {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * JOIN / LEAVE: a user entered or left the call.
     * PRESENT: sent by the server only, to someone who just joined, once per user already in the call.
     * CAMERA_ON / CAMERA_OFF: a user in the call started or stopped sending video.
     */
    public enum Type { JOIN, LEAVE, PRESENT, CAMERA_ON, CAMERA_OFF }

    private final Type type;

    public CallMessage(Instant _sent_at, Client client, Type type) {
        super(_sent_at, client);
        this.type = type;
    }

    public Type getType() { return type; }

    @Override
    public VBox getMessage(Client viewer) { return new VBox(); }

    @Override
    public String toString() { return "CallMessage " + type; }
}