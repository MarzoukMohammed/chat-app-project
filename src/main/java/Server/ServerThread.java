package Server;

import chatApp.messages.AbstractMessage;
import chatApp.messages.CallMessage;
import chatApp.messages.TextMessage;
import chatApp.messages.VideoFrameMessage;
import chatApp.messages.VoiceChunkMessage;
import Client.AiAssistant;

import java.io.*;
import java.net.Socket;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ServerThread extends Thread{

    // TODO: change to client object
    private Socket  socket;
    private Client client;
    private ClientConnection connection;

    private static final Map<String, ClientConnection> clients = new ConcurrentHashMap<>();

    public ServerThread(Socket _socket){
        socket = _socket;
    }

    public void broadCastMessage(AbstractMessage message){
        for(ClientConnection client : clients.values()){
            client.sendMessage(message);
        }
    }

    /** Call events go to everybody (so the chat can show "X joined the call"), except the user who caused them. */
    private void broadcastToOthers(AbstractMessage message) {
        for (ClientConnection other : clients.values()) {
            if (other != connection) {
                other.sendMessage(message);
            }
        }
    }

    /** Voice and video go only to the people who are in the call, and never back to the sender. */
    private void forwardToCall(AbstractMessage message) {
        for (ClientConnection other : clients.values()) {
            if (other != connection && other.isInCall()) {
                other.sendMedia(message);
            }
        }
    }

    /** Tells a user who just joined who is already in the call. */
    private void sendRoster() {
        for (ClientConnection other : clients.values()) {
            if (other == connection || !other.isInCall()) {
                continue;
            }
            connection.sendMessage(new CallMessage(Instant.now(), other.getCallClient(), CallMessage.Type.PRESENT));
            if (other.isCameraOn()) {
                connection.sendMessage(new CallMessage(Instant.now(), other.getCallClient(), CallMessage.Type.CAMERA_ON));
            }
        }
    }

    private static boolean isCallTraffic(AbstractMessage message) {
        return message instanceof CallMessage
                || message instanceof VoiceChunkMessage
                || message instanceof VideoFrameMessage;
    }

    private void handleCallTraffic(AbstractMessage message) {
        if (message instanceof VoiceChunkMessage || message instanceof VideoFrameMessage) {
            if (connection.isInCall()) {
                forwardToCall(message);
            }
            return;
        }

        CallMessage call = (CallMessage) message;
        switch (call.getType()) {
            case JOIN -> {
                if (!connection.isInCall()) {
                    boolean firstInCall = clients.values().stream().noneMatch(ClientConnection::isInCall);
                    connection.joinCall(call.getClient());
                    if (firstInCall) {
                        // a normal chat message, so everybody sees that a call is going on
                        broadCastMessage(new TextMessage(Instant.now(), call.getClient(),
                                "started a call. Press the call or video button to join."));
                    }
                    sendRoster();
                    broadcastToOthers(call);
                    System.out.println(call.getSender() + " joined the call");
                }
            }
            case LEAVE -> {
                if (connection.isInCall()) {
                    connection.leaveCall();
                    broadcastToOthers(call);
                    System.out.println(call.getSender() + " left the call");
                }
            }
            case CAMERA_ON, CAMERA_OFF -> {
                if (connection.isInCall()) {
                    connection.setCameraOn(call.getType() == CallMessage.Type.CAMERA_ON);
                    broadcastToOthers(call);
                }
            }
            case PRESENT -> {
                // only the server creates these
            }
        }
    }

    /** "@ai question": ask the AI on its own thread, then show "X asked ai" + "ai said" as one chat message. */
    private void askAi(TextMessage message) {
        String question = message.getContent().substring(3).trim();
        String asker = message.getClient().getUsername();
        new Thread(() -> {
            String answer = AiAssistant.ask(question);
            message.setContent(asker + " asked ai : " + question + "\nai said: " + answer);
            broadCastMessage(message);
        }, "ai-request").start();
    }

    @Override
    public void run() {
        try (ObjectInputStream in = new ObjectInputStream(
                socket.getInputStream())) {
            Object obj = in.readObject();

            if (obj instanceof String _clientUsername) {
                client = new Client(_clientUsername);
                connection = new ClientConnection(client, socket);
                clients.put(client.getId(), connection);
            } else {
                return;
            }

            while (true) {

                obj = in.readObject();

                if (obj instanceof AbstractMessage message) {

                    if (isCallTraffic(message)) {
                        handleCallTraffic(message);
                    } else if (message instanceof TextMessage text && text.getContent().matches("(?is)@ai(\\s.*)?")) {
                        askAi(text);
                    } else {
                        System.out.println( message.getSender() + ": " + message );
                        broadCastMessage(message);
                    }                }
            }

        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Client disconnected" + (client != null ? ": " + client.getUsername() : "."));
        }finally {
            if (client != null) {
                clients.remove(client.getId());
            }
            if (connection != null) {
                if (connection.isInCall()) {
                    // The user dropped out without saying goodbye, tell the others.
                    Client callClient = connection.getCallClient();
                    connection.leaveCall();
                    broadcastToOthers(new CallMessage(Instant.now(), callClient, CallMessage.Type.LEAVE));
                }
                connection.close();
            }
        }
    }
}
