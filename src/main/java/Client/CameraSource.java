package Client;

import java.awt.image.BufferedImage;
import java.io.IOException;

/** Where video frames come from. The real one is WebcamCameraSource. */
public interface CameraSource {

    /** Opens the camera. Throws if there is none, or it is used by another program. */
    void open() throws IOException;

    /** The latest frame, or null if there is none yet. */
    BufferedImage grab();

    void close();
}
