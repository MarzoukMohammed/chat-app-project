package chatApp.messages;

import Server.Client;
import chatApp.emojiConverter.EmojiOneConverter;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextFlow;

import java.security.Timestamp;
import java.time.Instant;

public class TextMessage extends AbstractMessage {

    private String content;
    private static final EmojiOneConverter EMOJI_CONVERTER = EmojiOneConverter.getInstance();

    public TextMessage(Instant _sent_at, String _sender, String _content){
        super(_sent_at, _sender);
        content = _content;
    }
    public TextMessage(Instant _sent_at, Client client, String _content){
        super(_sent_at, client);
        content = _content;
    }

    public String getContent(){
        return this.content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    @Override
    public VBox getMessage() {

        Label senderLabel = new Label(sender);
        senderLabel.getStyleClass().add("sender");

        TextFlow textFlow = EMOJI_CONVERTER.getTextWithEmojis(content);
        VBox message = new VBox(2, senderLabel, textFlow);
        message.getStyleClass().addAll("message", "message-sent");

        return message;
    }

    @Override
    public String toString() {

        return "TextMessage : at [" + sent_at + "] by [" + sender + "] have [" + content + "]";
    }
}
