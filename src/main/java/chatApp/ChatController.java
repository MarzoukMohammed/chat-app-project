package chatApp;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.VBox;

import java.util.prefs.Preferences;

public class ChatController {

    @FXML
    private ScrollPane scrollPane;

    @FXML
    private VBox messageContainer;

    @FXML
    private TextField messageInput;

    private static final String KEY_USERNAME = "username";
    private final Preferences prefs = Preferences.userNodeForPackage(ChatController.class);
    private String username;

    @FXML
    private void initialize() {
        username = prefs.get(KEY_USERNAME, null);

        if (username == null) {
            String name = "";
            while (name.isEmpty()){

                TextInputDialog dialog = new TextInputDialog();
                dialog.setTitle("Welcome");
                dialog.setHeaderText("Enter your name");
                dialog.setContentText("Name:");

                name = dialog.showAndWait().map(String::trim).orElse("");
                if (! name.isEmpty()) {
                    username = name;
                    prefs.put(KEY_USERNAME, name);
                }
            }
        }
    }

    @FXML
    private void onSend() {
        String text = messageInput.getText().trim();
        if (text.isEmpty()) {
            return;
        }

        String sender = "You";

        Label senderLabel = new Label(sender);
        senderLabel.getStyleClass().add("sender");


        Label textLabel = new Label(text);
        textLabel.setWrapText(true);

        VBox message = new VBox(2, senderLabel, textLabel);
        message.getStyleClass().addAll("message", "message-sent");

        messageContainer.getChildren().add(message);


        sender = "You";

        senderLabel = new Label(sender);
        senderLabel.getStyleClass().add("sender");


        textLabel = new Label(text);
        textLabel.setWrapText(true);

        message = new VBox(2, senderLabel, textLabel);
        message.getStyleClass().addAll("message", "message-received");

        messageContainer.getChildren().add(message);


        messageInput.clear();
    }

    @FXML
    private void onChooseFile(){
        System.out.println("choose file");
    }

    @FXML
    private void onEmoji(){
        System.out.println("emoji");
    }

    @FXML
    private void onVoice(){
        System.out.println("voice ");
    }
}