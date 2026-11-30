package Client;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.function.Consumer;

/**
 * Reads the camera about 10 times a second, shrinks each picture to 320 pixels wide,
 * compresses it to JPEG (around 10-20 KB) and gives it to onFrame.
 */
public class VideoCapture {

    static final int WIDTH = 320;
    private static final int FRAMES_PER_SECOND = 10;
    private static final float JPEG_QUALITY = 0.6f;

    private final CameraSource source;
    private final Consumer<byte[]> onFrame;
    private volatile boolean running;
    private Thread thread;

    public VideoCapture(Consumer<byte[]> onFrame) {
        this(new WebcamCameraSource(), onFrame);
    }

    public VideoCapture(CameraSource source, Consumer<byte[]> onFrame) {
        this.source = source;
        this.onFrame = onFrame;
    }

    /** Opens the camera and starts sending frames. Can take a second or two, so keep it off the UI thread. */
    public void start() throws IOException {
        source.open();
        running = true;
        thread = new Thread(this::loop, "video-capture");
        thread.setDaemon(true);
        thread.start();
    }

    private void loop() {
        long interval = 1_000_000_000L / FRAMES_PER_SECOND;
        while (running) {
            long started = System.nanoTime();
            try {
                BufferedImage image = source.grab();
                if (image != null) {
                    onFrame.accept(encode(image));
                }
            } catch (IOException | RuntimeException e) {
                System.out.println("Video frame skipped: " + e.getMessage());
            }
            long remaining = interval - (System.nanoTime() - started);
            if (remaining > 0) {
                try {
                    Thread.sleep(remaining / 1_000_000L, (int) (remaining % 1_000_000L));
                } catch (InterruptedException e) {
                    return;
                }
            }
        }
    }

    /** Stops sending and releases the camera. */
    public void stop() {
        running = false;
        if (thread != null) {
            thread.interrupt();
            try {
                thread.join(1000);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }
        source.close();
    }

    static byte[] encode(BufferedImage image) throws IOException {
        int width = Math.min(WIDTH, image.getWidth());
        int height = Math.max(1, image.getHeight() * width / image.getWidth());

        // JPEG has no transparency, so draw onto a plain RGB image (this also does the shrinking)
        BufferedImage rgb = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image, 0, 0, width, height, null);
        g.dispose();

        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        try {
            ImageWriteParam params = writer.getDefaultWriteParam();
            params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            params.setCompressionQuality(JPEG_QUALITY);

            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            // memory only, ImageIO.createImageOutputStream may write a temporary file
            try (ImageOutputStream stream = new MemoryCacheImageOutputStream(bytes)) {
                writer.setOutput(stream);
                writer.write(null, new IIOImage(rgb, null, null), params);
            }
            return bytes.toByteArray();
        } finally {
            writer.dispose();
        }
    }
}
