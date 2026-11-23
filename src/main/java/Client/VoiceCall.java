package Client;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.Consumer;
import javax.sound.sampled.*;

public class VoiceCall {

    private static final AudioFormat FORMAT = new AudioFormat(16000, 16, 1, true, false);
    private static final int CHUNK_BYTES = 1280; // 40 ms of audio
    private static final int MAX_QUEUED = 10;    // 400 ms of audio

    private final Consumer<byte[]> onChunk;
    private final Map<String, Speaker> speakers = new ConcurrentHashMap<>();
    private TargetDataLine mic;
    private volatile boolean active;
    private volatile boolean muted;

    public VoiceCall(Consumer<byte[]> onChunk) {
        this.onChunk = onChunk;
    }

    public void start() throws LineUnavailableException {
        mic = AudioSystem.getTargetDataLine(FORMAT);
        mic.open(FORMAT);
        mic.start();

        active = true;
        Thread capture = new Thread(() -> {
            byte[] buffer = new byte[CHUNK_BYTES];
            while (active) {
                int count = mic.read(buffer, 0, buffer.length);
                if (count > 0 && !muted) {
                    onChunk.accept(Arrays.copyOf(buffer, count));
                }
            }
        }, "voice-capture");
        capture.setDaemon(true);
        capture.start();
    }

    public void play(String speakerId, byte[] data) {
        if (active) {
            speakers.computeIfAbsent(speakerId, id -> new Speaker()).enqueue(data);
        }
    }

    public void removeSpeaker(String speakerId) {
        Speaker speaker = speakers.remove(speakerId);
        if (speaker != null) {
            speaker.close();
        }
    }

    public void setMuted(boolean muted) { this.muted = muted; }

    public void stop() {
        active = false;
        if (mic != null) { mic.stop(); mic.close(); }
        speakers.values().forEach(Speaker::close);
        speakers.clear();
    }

    private static class Speaker {
        private final BlockingQueue<byte[]> queue = new LinkedBlockingQueue<>();
        private final SourceDataLine line;
        private final Thread thread;

        Speaker() {
            try {
                line = AudioSystem.getSourceDataLine(FORMAT);
                line.open(FORMAT);
                line.start();
            } catch (LineUnavailableException e) {
                throw new RuntimeException(e);
            }
            thread = new Thread(() -> {
                try {
                    while (true) {
                        byte[] data = queue.take();
                        line.write(data, 0, data.length);
                    }
                } catch (InterruptedException ignored) {
                }
            }, "voice-speaker");
            thread.setDaemon(true);
            thread.start();
        }

        void enqueue(byte[] data) {
            if (queue.size() >= MAX_QUEUED) {
                queue.clear();
            }
            queue.offer(data);
        }

        void close() {
            thread.interrupt();
            line.stop();
            line.close();
        }
    }
}