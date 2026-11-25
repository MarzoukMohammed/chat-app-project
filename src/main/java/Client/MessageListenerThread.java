package Client;

import Server.Client;
import chatApp.messages.AbstractMessage;
import javafx.application.Platform;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.io.ObjectInput;
import java.io.ObjectInputStream;
import java.net.Socket;
import java.util.function.Predicate;

public class MessageListenerThread extends Thread{

    private VBox messageContainer;
    private Socket socket;
    private Client thisClient;
    // Gets every message first. Returns true if it handled the message (calls),
    // so that it is not displayed as a chat message.
    private Predicate<AbstractMessage> specialHandler;

    public MessageListenerThread(Socket _socket, VBox _messageContainer, Client _thisClient,
                                 Predicate<AbstractMessage> _specialHandler){
        socket = _socket;
        messageContainer = _messageContainer;
        thisClient = _thisClient;
        specialHandler = _specialHandler;
        setDaemon(true);
    }



    @Override
    public void run() {
        try {
            ObjectInput inputStream = new ObjectInputStream(socket.getInputStream());

            while (true) {

                Object obj = inputStream.readObject();

                if (obj instanceof AbstractMessage message) {
                    if (specialHandler.test(message)) {
                        continue;
                    }
//                    messageContainer.getChildren().add(((TextMessage) message).getMessage());
                    Platform.runLater(() -> {
                        messageContainer.getChildren().add(((AbstractMessage) message).getMessage(thisClient));
                    });
                }
            }
        } catch (IOException | ClassNotFoundException e){
            e.printStackTrace();
        }
    }
}
