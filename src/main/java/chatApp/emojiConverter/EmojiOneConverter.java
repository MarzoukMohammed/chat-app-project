package chatApp.emojiConverter;

import emojione.Emoji;
import emojione.EmojiOne;
import emojione.fx.ImageCache;
import javafx.geometry.Insets;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import java.util.Queue;

public class EmojiOneConverter {
    private static final EmojiOne EMOJI_ONE = EmojiOne.getInstance();
    private static final EmojiOneConverter INSTANCE = new EmojiOneConverter();

    private EmojiOneConverter(){}
    public static EmojiOneConverter getInstance(){
        return INSTANCE;
    }

    public TextFlow getTextWithEmojis(String text){
        TextFlow flowOutput = new TextFlow();

        Queue<Object> obs = EmojiOne.getInstance().toEmojiAndText(text);
        while(!obs.isEmpty()) {
            Object ob = obs.poll();
            if(ob instanceof String) {
                flowOutput.getChildren().add(
                        new Text((String) ob)
                );
            }
            else if(ob instanceof Emoji) {
                Emoji emoji = (Emoji) ob;
                flowOutput.getChildren().add(
                        createEmojiNode(emoji)
                );
            }
        }
        return flowOutput;
    }



    private Node createEmojiNode(Emoji emoji) {
        StackPane stackPane = new StackPane();
        stackPane.setPadding(new Insets(3));
        ImageView imageView = new ImageView();
        imageView.setFitWidth(24);
        imageView.setFitHeight(24);
        imageView.setImage(ImageCache.getInstance().getImage(
                EmojiOne.class.getResource("fx/png_40/" + emoji.getHex() + ".png").toExternalForm()
        ));
        stackPane.getChildren().add(imageView);

        Tooltip tooltip = new Tooltip(emoji.getShortname());
        Tooltip.install(stackPane, tooltip);
        stackPane.setCursor(Cursor.HAND);
        stackPane.setOnMouseEntered(e-> {
            stackPane.setStyle("-fx-background-color: #a6a6a6; -fx-background-radius: 3;");
        });
        stackPane.setOnMouseExited(e-> {
            stackPane.setStyle("");
        });

        // TODO: click an emoji to print it in you text input
        return stackPane;
    }
}
