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
    @FXML private Button videoButton;
    // set while we are in a call
    private volatile VoiceCall call;
    private volatile CallWindow callWindow;
    private volatile VideoCapture video;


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

                MessageListenerThread messageListener = new MessageListenerThread(socket, messageContainer, thisClient, this::handleCallMessage);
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
        sendToServer(message);
        messageInput.clear();
    }

    /** Every write to the server goes through here, so two threads never write at the same time. */
    private void sendToServer(AbstractMessage message) {
        if (out == null) {
            return;
        }
        synchronized (out) {
            try {
                out.writeObject(message);
                out.flush();
                out.reset();
            } catch (IOException e) {
                e.printStackTrace();
            }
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

    @FXML
    private void onCall() {
        if (callWindow == null) {
            joinCall(false);
        } else {
            callWindow.show();
        }
    }

    @FXML
    private void onVideoCall() {
        if (callWindow == null) {
            joinCall(true);
        } else {
            callWindow.show();
            if (video == null) {
                startCamera();
            }
        }
    }

    private void joinCall(boolean withVideo) {
        if (out == null || thisClient == null) {
            new Alert(Alert.AlertType.WARNING, "Not connected to the server yet.").show();
            return;
        }

        VoiceCall newCall = new VoiceCall(chunk ->
                sendToServer(new VoiceChunkMessage(Instant.now(), thisClient, chunk)));
        newCall.start();

        CallWindow window = new CallWindow(thisClient.getId(), thisClient.getUsername(), new CallWindow.Listener() {
            @Override
            public void onMicClicked() {
                VoiceCall current = call;
                CallWindow window = callWindow;
                if (current != null && window != null) {
                    boolean muted = !current.isMuted();
                    current.setMuted(muted);
                    window.setMuted(muted);
                }
            }

            @Override
            public void onCameraClicked() {
                if (video == null) {
                    startCamera();
                } else {
                    stopCamera(true);
                }
            }

            @Override
            public void onLeaveClicked() {
                leaveCall();
            }
        });

        // both must be set before JOIN is sent, the server answers it with the list of people already in the call
        call = newCall;
        callWindow = window;
        window.show();
        if (!callButton.getStyleClass().contains("in-call")) {
            callButton.getStyleClass().add("in-call");
        }

        sendToServer(new CallMessage(Instant.now(), thisClient, CallMessage.Type.JOIN));
        addNote("You joined the call");
        if (!newCall.hasMicrophone()) {
            addNote("No microphone found, you can listen but not talk.");
            window.setMuted(true);
        }
        if (withVideo) {
            startCamera();
        }
    }

    private void leaveCall() {
        stopCamera(false);

        VoiceCall currentCall = call;
        call = null;
        if (currentCall != null) {
            currentCall.stop();
        }

        CallWindow window = callWindow;
        callWindow = null;
        if (window != null) {
            window.close();
        }

        callButton.getStyleClass().remove("in-call");
        sendToServer(new CallMessage(Instant.now(), thisClient, CallMessage.Type.LEAVE));
        addNote("You left the call");
    }

    /** Opening a camera can take a few seconds, so it happens on its own thread. */
    private void startCamera() {
        VideoCapture capture = new VideoCapture(jpeg -> {
            sendToServer(new VideoFrameMessage(Instant.now(), thisClient, jpeg));
            CallWindow window = callWindow;
            if (window != null) {
                window.showFrame(thisClient.getId(), jpeg); // our own tile
            }
        });
        video = capture;

        new Thread(() -> {
            try {
                capture.start();
                if (video != capture || callWindow == null) {
                    // the user left the call, or turned the camera off again, while it was starting
                    capture.stop();
                    return;
                }
                sendToServer(new CallMessage(Instant.now(), thisClient, CallMessage.Type.CAMERA_ON));
                Platform.runLater(() -> {
                    CallWindow window = callWindow;
                    if (window != null) {
                        window.setCameraOn(true);
                    }
                });
            } catch (IOException e) {
                Platform.runLater(() -> {
                    if (video == capture) {
                        video = null;
                    }
                    CallWindow window = callWindow;
                    if (window != null) {
                        window.setCameraOn(false);
                    }
                    new Alert(Alert.AlertType.WARNING, "Could not start the camera: " + e.getMessage()).show();
                });
            }
        }, "camera-start").start();
    }

    private void stopCamera(boolean tellOthers) {
        VideoCapture capture = video;
        video = null;
        CallWindow window = callWindow;
        if (window != null) {
            window.setCameraOn(false);
        }
        if (capture != null) {
            new Thread(() -> {
                capture.stop();
                if (tellOthers) {
                    sendToServer(new CallMessage(Instant.now(), thisClient, CallMessage.Type.CAMERA_OFF));
                }
            }, "camera-stop").start();
        }
    }

    private void addNote(String text) {
        Label note = new Label(text);
        note.setStyle("-fx-text-fill: #777777; -fx-font-style: italic;");
        messageContainer.getChildren().add(note);
    }

    /**
     * Gets every incoming message before it is shown in the chat.
     * Returns true for call messages, so they are not shown as chat messages.
     * Runs on the thread that reads from the socket.
     */
    private boolean handleCallMessage(AbstractMessage message) {
        if (!(message instanceof VoiceChunkMessage) && !(message instanceof VideoFrameMessage)
                && !(message instanceof CallMessage)) {
            return false;
        }

        Client sender = message.getClient();
        if (thisClient == null || sender.getId().equals(thisClient.getId())) {
            return true;
        }
        String id = sender.getId();

        if (message instanceof VoiceChunkMessage chunk) {
            VoiceCall current = call;
            if (current != null) {
                current.play(id, chunk.getData());
            }
        } else if (message instanceof VideoFrameMessage frame) {
            CallWindow window = callWindow;
            if (window != null) {
                window.showFrame(id, frame.getData());
            }
        } else if (message instanceof CallMessage callMessage) {
            String name = sender.getUsername();
            Platform.runLater(() -> onCallEvent(callMessage.getType(), id, name));
        }
        return true;
    }

    /** Runs on the JavaFX thread. */
    private void onCallEvent(CallMessage.Type type, String id, String name) {
        CallWindow window = callWindow;
        switch (type) {
            case JOIN -> {
                addNote(name + " joined the call");
                if (window != null) {
                    window.addParticipant(id, name);
                }
            }
            case PRESENT -> {
                if (window != null) {
                    window.addParticipant(id, name);
                }
            }
            case LEAVE -> {
                addNote(name + " left the call");
                VoiceCall current = call;
                if (current != null) {
                    current.removeSpeaker(id);
                }
                if (window != null) {
                    window.removeParticipant(id);
                }
            }
            case CAMERA_ON -> {
                if (window != null) {
                    window.setParticipantCamera(id, true);
                }
            }
            case CAMERA_OFF -> {
                if (window != null) {
                    window.setParticipantCamera(id, false);
                }
            }
        }
    }

    private void addTextToInput(String text){
        messageInput.appendText(" " + text + " ");
    }
}