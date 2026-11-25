package chatApp.messages;

import Server.Client;
import javafx.scene.layout.VBox;

import java.io.Serial;
import java.time.Instant;

/** One JPEG-compressed webcam frame, sent only to the people who are in the call. */
public class VideoFrameMessage extends AbstractMessage {

    @Serial
    private static final long serialVersionUID = 1L;

    private final byte[] data;

    public VideoFrameMessage(Instant _sent_at, Client client, byte[] data) {
        super(_sent_at, client);
        this.data = data;
    }

    public byte[] getData() { return data; }

    @Override
    public VBox getMessage(Client viewer) { return new VBox(); }

    @Override
    public String toString() { return "video frame"; }
}
