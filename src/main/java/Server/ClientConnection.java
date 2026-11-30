package Server;

import chatApp.messages.AbstractMessage;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class ClientConnection {

    /** A voice or video packet that waited longer than this is useless, so it is dropped instead of sent. */
    private static final long MEDIA_MAX_AGE_NANOS = 500_000_000L;
    /** If this many messages are already waiting for a client, new media for it is dropped. */
    private static final int MAX_QUEUED = 200;

    private record Outgoing(AbstractMessage message, long expiresAt) { }

    private final Client client;
    private final Socket socket;
    private final ObjectOutputStream out;

    // Every client has its own queue and writer thread, so one slow client cannot hold up the others.
    private final BlockingQueue<Outgoing> queue = new LinkedBlockingQueue<>();
    private final Thread writer;

    // Call state. callClient is the Client object the user sent with its JOIN message,
    // it is the identity the other users know this person by.
    private volatile boolean inCall;
    private volatile boolean cameraOn;
    private volatile Client callClient;

    public ClientConnection(Client client, Socket socket) {
        try {
            this.client = client;
            this.socket = socket;
            this.out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
        } catch (IOException e ){
            e.printStackTrace();
            throw new RuntimeException(e);
        }
        writer = new Thread(this::writeLoop, "writer-" + client.getUsername());
        writer.setDaemon(true);
        writer.start();
    }

    private void writeLoop() {
        try {
            while (true) {
                Outgoing next = queue.take();
                if (next.expiresAt != 0 && System.nanoTime() - next.expiresAt > 0) {
                    continue; // stale voice/video packet
                }
                out.writeObject(next.message);
                out.flush();
                out.reset();
            }
        } catch (InterruptedException ignored) {
            // close() was called
        } catch (IOException e) {
            close();
        }
    }

    /** Chat messages and call events: always delivered, in order. */
    public void sendMessage(AbstractMessage message) {
        queue.offer(new Outgoing(message, 0));
    }

    /** Voice and video: delivered in order, but dropped when the client cannot keep up. */
    public void sendMedia(AbstractMessage message) {
        if (queue.size() < MAX_QUEUED) {
            queue.offer(new Outgoing(message, System.nanoTime() + MEDIA_MAX_AGE_NANOS));
        }
    }

    public void close() {
        writer.interrupt();
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }

    public void joinCall(Client callClient) {
        this.callClient = callClient;
        this.cameraOn = false;
        this.inCall = true;
    }

    public void leaveCall() {
        inCall = false;
        cameraOn = false;
    }

    public boolean isInCall() { return inCall; }
    public boolean isCameraOn() { return cameraOn; }
    public void setCameraOn(boolean cameraOn) { this.cameraOn = cameraOn; }
    public Client getCallClient() { return callClient; }

    public Client getClient() { return client; }
    public Socket getSocket() { return socket; }
}
