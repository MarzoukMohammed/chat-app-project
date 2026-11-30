package chatApp.messages;

import Server.Client;
import chatApp.emojiConverter.EmojiOneConverter;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextFlow;

import java.io.Serial;
import java.security.Timestamp;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class TextMessage extends AbstractMessage {

    @Serial
    private static final long serialVersionUID = 1L;
    private String content;
    private static final EmojiOneConverter EMOJI_CONVERTER = EmojiOneConverter.getInstance();

    public TextMessage(Instant _sentAt, Client client, String _content){
        super(_sentAt, client);
        content = _content;
    }

    public String getContent(){
        return this.content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    @Override
    public VBox getMessage(Client viewer) {

        Label senderLabel = new Label(client.getUsername());
        senderLabel.getStyleClass().add("sender");

        TextFlow textFlow = EMOJI_CONVERTER.getTextWithEmojis(content);

        Label time = new Label(sentAt.atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("hh:mm a")));
        time.setStyle("-fx-font-size: 10px;");


        VBox message = new VBox(2, senderLabel, textFlow, time);
        message.getStyleClass().addAll(
                "message",
                (client.getId().equals(viewer.getId()))? "message-sent" : "message-received"
        );
        return message;
    }

    @Override
    public String toString() {

        return "TextMessage : at [" + sentAt + "] by [" + client.getUsername() + "] have [" + content + "]";
    }
}
