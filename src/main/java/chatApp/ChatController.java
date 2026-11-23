package chatApp;

import Server.Client;
import Client.ServerDiscovery;
import chatApp.messages.*;
import emojione.fx.EmojiListController;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import Client.*;
import javafx.geometry.Bounds;
import javafx.scene.layout.StackPane;
import javafx.stage.Popup;

import javax.sound.sampled.LineUnavailableException;
import java.io.File;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.time.Instant;
import java.util.prefs.Preferences;

public class ChatController {

    @FXML
    private ScrollPane scrollPane;

    @FXML
    private  Button voiceButton;

    @FXML
    private VBox messageContainer;

    @FXML
    private Button emojiButton;

    @FXML
    private TextField messageInput;

    @FXML private Button callButton;
    private VoiceCall call;

    private Client thisClient;
    private AudioRecorder recorder;
    private boolean recording = false;
    private Popup emojiPopup;

    private static final String KEY_USERNAME = "username";
    private final Preferences prefs = Preferences.userNodeForPackage(ChatController.class);


    private Socket socket;
    private ObjectOutputStream out;

    @FXML
    private void initialize() {
        String name = prefs.get(KEY_USERNAME, null);

        if (name == null) {
            name = "";
            while (name.isEmpty()){

                TextInputDialog dialog = new TextInputDialog();
                dialog.setTitle("Welcome");
                dialog.setHeaderText("Enter your name");
                dialog.setContentText("Name:");

                name = dialog.showAndWait().map(String::trim).orElse("");
            }
            name = name;
            prefs.put(KEY_USERNAME, name);
        }
        String localName = name;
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


                socket = newSocket;
                thisClient = new Client(localName);

                out = new ObjectOutputStream(socket.getOutputStream());
                out.flush();

                out.writeObject(localName);
                out.flush();

                MessageListenerThread messageListener = new MessageListenerThread(socket, messageContainer, thisClient);
                messageListener.start();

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
        messageContainer.heightProperty().addListener((obs, oldHeight, newHeight) -> {
            scrollPane.setVvalue(1.0);
        });
    }

    @FXML
    private void onSend() {
        String text = messageInput.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        AbstractMessage message = new TextMessage(Instant.now(), thisClient, text);
        try {
            out.writeObject(message);
            out.flush();

            messageInput.clear();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void onChooseFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose a file");
        File file = chooser.showOpenDialog(messageInput.getScene().getWindow());
        if (file == null) {
            return;
        }

        if (file.length() > FileMessage.MAX_SIZE) {
            new Alert(Alert.AlertType.WARNING,
                    "File is too large. Maximum size is "
                            + (FileMessage.MAX_SIZE / (1024 * 1024)) + " MB.").show();
            return;
        }

        new Thread(() -> {
            try {
                byte[] data = Files.readAllBytes(file.toPath());
                FileMessage message = new FileMessage(Instant.now(), thisClient, file.getName(), data);
                synchronized (out) {
                    out.writeObject(message);
                    out.flush();
                    out.reset();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }).start();
    }

    @FXML
    private void onEmoji() {
        try {
            if (emojiPopup == null) {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/emojione/fx/EmojiList.fxml"));
                Parent root = loader.load();

                EmojiListController emojiListController = loader.getController();
                emojiListController.setCallback(this::addTextToInput);

                StackPane box = new StackPane(root);
                box.setStyle("-fx-background-color: white; -fx-border-color: #b0b0b0; -fx-border-radius: 5; -fx-background-radius: 5;");

                emojiPopup = new Popup();
                emojiPopup.setAutoHide(true);
                emojiPopup.getContent().add(box);
            }

            Bounds b = emojiButton.localToScreen(emojiButton.getBoundsInLocal());
            emojiPopup.show(emojiButton, b.getMaxX(), b.getMaxY());
            emojiPopup.setY(b.getMinY() - emojiPopup.getHeight());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void onImage() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose an image");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"));
        File file = chooser.showOpenDialog(messageInput.getScene().getWindow());
        if (file == null) {
            return;
        }

        if (file.length() > ImageMessage.MAX_SIZE) {
            new Alert(Alert.AlertType.WARNING,
                    "Image is too large. Maximum size is "
                            + (ImageMessage.MAX_SIZE / (1024 * 1024)) + " MB.").show();
            return;
        }

        new Thread(() -> {
            try {
                byte[] data = Files.readAllBytes(file.toPath());
                ImageMessage message = new ImageMessage(Instant.now(), thisClient, data);
                synchronized (out) {
                    out.writeObject(message);
                    out.flush();
                    out.reset();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }).start();
    }

    @FXML
    private void onVoice(){
        if (!recording) {

            // Start recording
            // todo change button color to alert user that i'm recording
            voiceButton.setStyle("-fx-background-color: green;");
            try {
                recorder = new AudioRecorder();
                recorder.start();

                recording = true;
                System.out.println("Recording started...");

            } catch (LineUnavailableException e) {
                e.printStackTrace();
            }

        } else {

            // Stop recording and send audio
            recording = false;
            voiceButton.setStyle("-fx-background-color: none;");

            new Thread(() -> {
                try {
                    byte[] audio = recorder.stop();

                    AudioMessage message = new AudioMessage(
                            Instant.now(),
                            thisClient,
                            audio
                    );

                    synchronized (out) {
                        out.writeObject(message);
                        out.flush();
                        out.reset();
                    }

                    System.out.println("Audio sent!");

                } catch (Exception e) {
                    e.printStackTrace();
                }
            }).start();
        }
    }

//    @FXML
//    private void onCall() {
//        if (call == null) {
//            joinCall();
//            sendToServer(new CallMessage(Instant.now(), thisClient, CallMessage.Type.JOIN));
//        } else {
//            leaveCall();
//            sendToServer(new CallMessage(Instant.now(), thisClient, CallMessage.Type.LEAVE));
//        }
//    }
//
//    private void joinCall() {
//        try {
//            call = new VoiceCall(chunk ->
//                    sendToServer(new VoiceChunkMessage(Instant.now(), thisClient, chunk)));
//            call.start();
//            callButton.getStyleClass().add("in-call");
//            addNote("You joined the call");
//        } catch (LineUnavailableException e) {
//            call = null;
//            e.printStackTrace();
//        }
//    }
//
//    private void leaveCall() {
//        if (call != null) {
//            call.stop();
//            call = null;
//        }
//        callButton.getStyleClass().remove("in-call");
//        addNote("You left the call");
//    }
//
//    private void addNote(String text) {
//        Label note = new Label(text);
//        note.setStyle("-fx-text-fill: #777777; -fx-font-style: italic;");
//        messageContainer.getChildren().add(note);
//    }
//
//    private boolean handleCallMessage(AbstractMessage message) {
//        if (!(message instanceof VoiceChunkMessage) && !(message instanceof CallMessage)) {
//            return false;
//        }
//
//        String senderId = message.getClient().getId();
//        if (senderId.equals(thisClient.getId())) {
//            return true;
//        }
//
//        VoiceCall current = call;
//
//        if (message instanceof VoiceChunkMessage chunk) {
//            if (current != null) {
//                current.play(senderId, chunk.getData());
//            }
//        } else if (message instanceof CallMessage callMessage) {
//            String name = message.getClient().getUsername();
//            if (callMessage.getType() == CallMessage.Type.JOIN) {
//                Platform.runLater(() -> addNote(name + " joined the call"));
//            } else {
//                if (current != null) {
//                    current.removeSpeaker(senderId);
//                }
//                Platform.runLater(() -> addNote(name + " left the call"));
//            }
//        }
//        return true;
//    }

    private void addTextToInput(String text){
        messageInput.appendText(" " + text + " ");
    }
}