package chatApp.messages;

import java.io.Serial;
import java.time.Instant;

import Server.Client;
import javafx.scene.layout.VBox;

public class VoiceChunkMessage extends AbstractMessage {

    @Serial
    private static final long serialVersionUID = 1L;

    private final byte[] data;

    public VoiceChunkMessage(Instant _sent_at, Client client, byte[] data) {
        super(_sent_at, client);
        this.data = data;
    }

    public byte[] getData() { return data; }

    @Override
    public VBox getMessage(Client viewer) { return new VBox(); }

    @Override
    public String toString() { return "voice chunk"; }
}