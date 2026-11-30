package Client;

import com.github.sarxos.webcam.Webcam;

import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.io.IOException;

/** The computer's default webcam, through the webcam-capture library. */
public class WebcamCameraSource implements CameraSource {

    private Webcam webcam;

    @Override
    public void open() throws IOException {
        try {
            Webcam found = Webcam.getDefault();
            if (found == null) {
                throw new IOException("No camera found");
            }
            Dimension size = pickSize(found.getViewSizes());
            if (size != null) {
                found.setViewSize(size);
            }
            if (!found.open()) {
                throw new IOException("Could not open " + found.getName());
            }
            webcam = found;
        } catch (RuntimeException | LinkageError e) {
            // the library throws unchecked exceptions, and fails with a LinkageError when it has no driver for this system
            throw new IOException("Camera not available: " + e.getMessage(), e);
        }
    }

    /** The smallest size that is at least as wide as the frames we send, otherwise the biggest one. */
    private static Dimension pickSize(Dimension[] sizes) {
        Dimension best = null;
        if (sizes == null) {
            return null;
        }
        for (Dimension size : sizes) {
            if (size.width >= VideoCapture.WIDTH) {
                if (best == null || size.width < best.width) {
                    best = size;
                }
            }
        }
        if (best == null) {
            for (Dimension size : sizes) {
                if (best == null || size.width > best.width) {
                    best = size;
                }
            }
        }
        return best;
    }

    @Override
    public BufferedImage grab() {
        Webcam current = webcam;
        return current == null ? null : current.getImage();
    }

    @Override
    public void close() {
        Webcam current = webcam;
        webcam = null;
        if (current != null) {
            current.close();
        }
    }
}
