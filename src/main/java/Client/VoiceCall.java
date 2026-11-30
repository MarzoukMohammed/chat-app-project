package Client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import javax.sound.sampled.*;

/**
 * The audio side of a call.
 *
 * Sending: the microphone is read in 40 ms chunks, and every chunk goes to onChunk.
 * Receiving: chunks from every other person arrive in play(). Each person has a small buffer,
 * and one mixer thread adds the buffers together and writes the result to a single speaker line.
 * That is what lets several people talk at the same time.
 */
public class VoiceCall {

    private static final AudioFormat FORMAT = new AudioFormat(16000, 16, 1, true, false);
    static final int CHUNK_BYTES = 1280;      // 40 ms of audio
    static final int PREBUFFER = 2;           // chunks a speaker must have queued before we start playing them
    static final int MAX_QUEUED = 8;          // 320 ms: if more piles up, the oldest chunks are dropped
    private static final int LINE_BUFFER_BYTES = CHUNK_BYTES * 3; // keeps playback delay low

    private final Consumer<byte[]> onChunk;
    private final Map<String, SpeakerBuffer> speakers = new ConcurrentHashMap<>();
    private TargetDataLine mic;
    private SourceDataLine speaker;
    private volatile boolean active;
    private volatile boolean muted;

    public VoiceCall(Consumer<byte[]> onChunk) {
        this.onChunk = onChunk;
    }

    /**
     * Opens the audio devices. A missing microphone or speaker does not stop the call:
     * the user can still take part in the other direction, and see the video.
     */
    public void start() {
        if (active) {
            return;
        }
        active = true;

        try {
            SourceDataLine line = AudioSystem.getSourceDataLine(FORMAT);
            line.open(FORMAT, LINE_BUFFER_BYTES);
            line.start();
            speaker = line;
            Thread mixer = new Thread(this::mixLoop, "voice-mixer");
            mixer.setDaemon(true);
            mixer.start();
        } catch (LineUnavailableException | IllegalArgumentException e) {
            System.out.println("No audio output available: " + e.getMessage());
        }

        try {
            TargetDataLine line = AudioSystem.getTargetDataLine(FORMAT);
            line.open(FORMAT);
            line.start();
            mic = line;
            Thread capture = new Thread(this::captureLoop, "voice-capture");
            capture.setDaemon(true);
            capture.start();
        } catch (LineUnavailableException | IllegalArgumentException e) {
            System.out.println("No microphone available: " + e.getMessage());
        }
    }

    private void captureLoop() {
        byte[] buffer = new byte[CHUNK_BYTES];
        try {
            while (active) {
                int count = mic.read(buffer, 0, buffer.length);
                if (count > 0 && !muted) {
                    onChunk.accept(Arrays.copyOf(buffer, count));
                }
            }
        } catch (RuntimeException ignored) {
            // the microphone was closed while reading
        }
    }

    private void mixLoop() {
        byte[] silence = new byte[CHUNK_BYTES];
        try {
            while (active) {
                List<byte[]> frames = new ArrayList<>();
                for (SpeakerBuffer buffer : speakers.values()) {
                    byte[] frame = buffer.next();
                    if (frame != null) {
                        frames.add(frame);
                    }
                }
                byte[] mixed = frames.isEmpty() ? silence : mixFrames(frames);
                // blocks while the line buffer is full, which is what paces this loop
                speaker.write(mixed, 0, mixed.length);
            }
        } catch (RuntimeException ignored) {
            // the speaker was closed while writing
        }
    }

    /** Called with each chunk received from another person. */
    public void play(String speakerId, byte[] data) {
        if (active && speaker != null) {
            speakers.computeIfAbsent(speakerId, id -> new SpeakerBuffer()).add(data);
        }
    }

    public void removeSpeaker(String speakerId) {
        speakers.remove(speakerId);
    }

    public void setMuted(boolean muted) { this.muted = muted; }
    public boolean isMuted() { return muted; }
    public boolean hasMicrophone() { return mic != null; }
    public boolean hasSpeaker() { return speaker != null; }

    public void stop() {
        active = false;
        if (mic != null) {
            mic.stop();
            mic.close();
        }
        if (speaker != null) {
            speaker.stop();
            speaker.flush();
            speaker.close();
        }
        speakers.clear();
    }

    /**
     * Adds 16-bit little-endian PCM chunks together, sample by sample.
     * Sums that are too loud are cut off at the maximum instead of wrapping around, which would crackle.
     */
    static byte[] mixFrames(List<byte[]> frames) {
        if (frames.size() == 1) {
            return frames.get(0);
        }
        int length = 0;
        for (byte[] frame : frames) {
            length = Math.max(length, frame.length);
        }
        length &= ~1; // whole samples only
        byte[] mixed = new byte[length];
        for (int i = 0; i < length; i += 2) {
            int sum = 0;
            for (byte[] frame : frames) {
                if (i + 1 < frame.length) {
                    sum += (short) ((frame[i] & 0xFF) | (frame[i + 1] << 8));
                }
            }
            sum = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, sum));
            mixed[i] = (byte) sum;
            mixed[i + 1] = (byte) (sum >> 8);
        }
        return mixed;
    }

    /**
     * The chunks of one person, waiting to be played.
     * Playing starts only after PREBUFFER chunks have arrived, so small delays on the network
     * do not turn into gaps. If the buffer runs empty it waits for PREBUFFER chunks again.
     */
    static class SpeakerBuffer {
        private final Deque<byte[]> queue = new ArrayDeque<>();
        private boolean playing;

        synchronized void add(byte[] chunk) {
            queue.addLast(chunk);
            while (queue.size() > MAX_QUEUED) {
                queue.removeFirst();
            }
        }

        /** The next chunk to play, or null if this person is silent right now. */
        synchronized byte[] next() {
            if (!playing) {
                if (queue.size() < PREBUFFER) {
                    return null;
                }
                playing = true;
            }
            byte[] chunk = queue.pollFirst();
            if (chunk == null) {
                playing = false;
            }
            return chunk;
        }
    }
}
