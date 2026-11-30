package Client;


import javax.sound.sampled.*;
import java.io.*;

public class AudioRecorder {

    private static final AudioFormat FORMAT =
            new AudioFormat(44100, 16, 1, true, false);

    private TargetDataLine microphone;
    private ByteArrayOutputStream audioData;
    private Thread recordingThread;

    private volatile boolean recording;

    public void start() throws LineUnavailableException {

        DataLine.Info info = new DataLine.Info(
                TargetDataLine.class, FORMAT
        );

        microphone = (TargetDataLine) AudioSystem.getLine(info);

        microphone.open(FORMAT);
        microphone.start();

        audioData = new ByteArrayOutputStream();
        recording = true;

        recordingThread = new Thread(() -> {

            byte[] buffer = new byte[4096];

            try {
                while (recording) {
                    int count = microphone.read(
                            buffer, 0, buffer.length
                    );

                    if (count > 0) {
                        audioData.write(buffer, 0, count);
                    }
                }
            } catch (IllegalStateException ignored) {
                // Microphone was closed.
            }

        });

        recordingThread.start();
    }

    public byte[] stop() throws Exception {

        recording = false;

        microphone.stop();
        microphone.close();

        recordingThread.join();

        byte[] pcm = audioData.toByteArray();

        // Convert raw PCM into WAV format
        ByteArrayOutputStream wav = new ByteArrayOutputStream();

        ByteArrayInputStream input =
                new ByteArrayInputStream(pcm);

        AudioInputStream audioInput = new AudioInputStream(
                input,
                FORMAT,
                pcm.length / FORMAT.getFrameSize()
        );

        AudioSystem.write(
                audioInput,
                AudioFileFormat.Type.WAVE,
                wav
        );

        audioInput.close();

        return wav.toByteArray();
    }
}
