package chatApp.messages;

import Server.Client;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import java.io.ByteArrayInputStream;
import java.io.Serial;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class ImageMessage extends AbstractMessage {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final long MAX_SIZE = 5L * 1024 * 1024; // 5 MB

    private final byte[] data;

    public ImageMessage(Instant _sent_at, Client client, byte[] data) {
        super(_sent_at, client);
        this.data = data;
    }

    @Override
    public VBox getMessage(Client viewer) {
        Label senderLabel = new Label(client.getUsername());
        senderLabel.getStyleClass().add("sender");

        Image image = new Image(new ByteArrayInputStream(data));
        ImageView imageView = new ImageView(image);
        imageView.setPreserveRatio(true);
        imageView.setFitWidth(Math.min(300, image.getWidth()));
        imageView.getStyleClass().add("message-image");


        Label time = new Label(sentAt.atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("hh:mm a")));
        time.setStyle("-fx-font-size: 10px;");

        VBox message = new VBox(4, senderLabel, imageView, time);
        message.getStyleClass().addAll(
                "message",
                client.getId().equals(viewer.getId()) ? "message-sent" : "message-received"
        );
        return message;
    }


    @Override
    public String toString() {
        return "ImageMessage : at [" + sentAt + "] by [" + client.getUsername() + "] size [" + data.length + " bytes]";
    }
}