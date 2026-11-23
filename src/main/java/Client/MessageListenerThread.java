package Client;

import Server.Client;
import chatApp.messages.AbstractMessage;
import javafx.application.Platform;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.io.ObjectInput;
import java.io.ObjectInputStream;
import java.net.Socket;

public class MessageListenerThread extends Thread{

    private VBox messageContainer;
    private Socket socket;
    private Client thisClient;

    public MessageListenerThread(Socket _socket, VBox _messageContainer, Client _thisClient){
        socket = _socket;
        messageContainer = _messageContainer;
        thisClient = _thisClient;
    }



    @Override
    public void run() {
        try {
            ObjectInput inputStream = new ObjectInputStream(socket.getInputStream());

            while (true) {

                Object obj = inputStream.readObject();

                if (obj instanceof AbstractMessage message) {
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
