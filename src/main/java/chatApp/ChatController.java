package chatApp;

import Server.Client;
import Client.ServerDiscovery;
import chatApp.messages.AbstractMessage;
import chatApp.messages.TextMessage;
import emojione.fx.EmojiListController;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Instant;
import java.util.prefs.Preferences;

public class ChatController {

    @FXML
    private ScrollPane scrollPane;

    @FXML
    private VBox messageContainer;

    @FXML
    private TextField messageInput;

    private Client thisClient;

    private static final String KEY_USERNAME = "username";
    private final Preferences prefs = Preferences.userNodeForPackage(ChatController.class);
    private String username;


    private Socket socket;
    private ObjectOutputStream out;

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
            }
            username = name;
            prefs.put(KEY_USERNAME, name);
        }
        new Thread(() -> {
            try {
                InetSocketAddress server = ServerDiscovery.findServer();

                if (server == null) {
                    Platform.runLater(() -> {
                        Alert alert = new Alert(Alert.AlertType.ERROR);
                        alert.setTitle("Connection Error");
                        alert.setHeaderText("Server not found");
                        alert.setContentText(
                                "Unable to find the chat server.\n" +
                                        "Please make sure the server is running and try again."
                        );

                        alert.showAndWait();

                        Platform.exit();
                    });
                    return;
                }

                Socket newSocket = new Socket(
                        server.getAddress(),
                        server.getPort()
                );

                ObjectOutputStream newOut =
                        new ObjectOutputStream(newSocket.getOutputStream());

                newOut.flush();

                newOut.writeObject(username);
                newOut.flush();

                socket = newSocket;
                out = newOut;
            } catch (IOException e) {
                Platform.runLater(() -> {
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Connection Error");
                    alert.setHeaderText("Unable to connect to server");
                    alert.setContentText("Please check your connection and try again.");

                    alert.showAndWait();
                    Platform.exit();
                });
            }
        }).start();
    }

    @FXML
    private void onSend() {
        String text = messageInput.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        AbstractMessage message = new TextMessage(Instant.now(), username, text);
        try {
            out.writeObject(message);
            out.flush();

            messageInput.clear();

        } catch (IOException e) {
            e.printStackTrace();
        }
        messageContainer.getChildren().add(message.getMessage());
    }

    @FXML
    private void onChooseFile(){
        System.out.println("choose file");
    }

    @FXML
    private void onEmoji(){
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/emojione/fx/EmojiList.fxml"));
            Parent root = loader.load();

            EmojiListController emojiListController = loader.getController();
            emojiListController.setCallback(this::addTextToInput);

            Stage stage = new Stage();
            stage.setTitle("Emojis List");
            stage.setScene(new Scene(root, 392, 300));
            stage.initOwner(messageInput.getScene().getWindow());
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void onVoice(){
        System.out.println("voice ");
    }


    private void addTextToInput(String text){
        messageInput.appendText(" " + text + " ");
    }
}