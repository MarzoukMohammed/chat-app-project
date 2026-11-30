package chatApp;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;

import java.io.ByteArrayInputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The window shown during a call: one tile per person (their video, or their initial when the camera is off)
 * and the microphone, camera and hang up buttons.
 *
 * The window only draws things. What the buttons do is decided by the Listener.
 * Everything must be called from the JavaFX thread, except showFrame, which can be called from any thread.
 */
public class CallWindow {

    public interface Listener {
        void onMicClicked();
        void onCameraClicked();
        void onLeaveClicked();
    }

    private static final String MIC_ON_ICON = "M12 14c1.66 0 2.99-1.34 2.99-3L15 5c0-1.66-1.34-3-3-3S9 3.34 9 5v6c0 1.66 1.34 3 3 3zm5.3-3c0 3-2.54 5.1-5.3 5.1S6.7 14 6.7 11H5c0 3.41 2.72 6.23 6 6.72V21h2v-3.28c3.28-.48 6-3.3 6-6.72h-1.7z";
    private static final String MIC_OFF_ICON = "M19 11h-1.7c0 .74-.16 1.43-.43 2.05l1.23 1.23c.56-.98.9-2.09.9-3.28zm-4.02.17c0-.06.02-.11.02-.17V5c0-1.66-1.34-3-3-3S9 3.34 9 5v.18l5.98 5.99zM4.27 3L3 4.27l6.01 6.01V11c0 1.66 1.33 3 2.99 3 .22 0 .44-.03.65-.08l1.66 1.66c-.71.33-1.5.52-2.31.52-2.76 0-5.3-2.1-5.3-5.1H5c0 3.41 2.72 6.23 6 6.72V21h2v-3.28c.91-.13 1.77-.45 2.54-.9L19.73 21 21 19.73 4.27 3z";
    private static final String CAMERA_ON_ICON = "M17 10.5V7c0-.55-.45-1-1-1H4c-.55 0-1 .45-1 1v10c0 .55.45 1 1 1h12c.55 0 1-.45 1-1v-3.5l4 4v-11l-4 4z";
    private static final String CAMERA_OFF_ICON = "M21 6.5l-4 4V7c0-.55-.45-1-1-1H9.82L21 17.18V6.5zM3.27 2L2 3.27 4.73 6H4c-.55 0-1 .45-1 1v10c0 .55.45 1 1 1h12c.21 0 .39-.08.54-.18L19.73 21 21 19.73 3.27 2z";
    private static final String HANG_UP_ICON = "M12 9c-1.6 0-3.15.25-4.6.72v3.1c0 .39-.23.74-.56.9-.98.49-1.87 1.12-2.66 1.85-.18.18-.43.28-.7.28-.28 0-.53-.11-.71-.29L.29 13.08c-.18-.17-.29-.42-.29-.7 0-.28.11-.53.29-.71C3.34 8.78 7.46 7 12 7s8.66 1.78 11.71 4.67c.18.18.29.43.29.71 0 .28-.11.53-.29.71l-2.48 2.48c-.18.18-.43.29-.71.29-.27 0-.52-.11-.7-.28-.79-.73-1.68-1.36-2.66-1.85-.33-.16-.56-.51-.56-.9v-3.1C15.15 9.25 13.6 9 12 9z";

    private static final double TILE_WIDTH = 240;
    private static final double TILE_HEIGHT = 180;

    private final Stage stage = new Stage();
    private final FlowPane grid = new FlowPane(12, 12);
    // looked up from the network thread (showFrame), changed only on the JavaFX thread
    private final Map<String, Tile> tiles = new ConcurrentHashMap<>();
    private final String localId;

    private final Button micButton = new Button();
    private final Button cameraButton = new Button();
    private final SVGPath micIcon = new SVGPath();
    private final SVGPath cameraIcon = new SVGPath();

    public CallWindow(String localId, String localName, Listener listener) {
        this.localId = localId;

        grid.getStyleClass().add("call-grid");
        grid.setAlignment(Pos.CENTER);
        ScrollPane scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("call-scroll");

        micIcon.getStyleClass().add("call-icon");
        micButton.setGraphic(micIcon);
        micButton.getStyleClass().add("call-button");
        micButton.setTooltip(new Tooltip("Mute / unmute"));
        micButton.setOnAction(e -> listener.onMicClicked());

        cameraIcon.getStyleClass().add("call-icon");
        cameraButton.setGraphic(cameraIcon);
        cameraButton.getStyleClass().add("call-button");
        cameraButton.setTooltip(new Tooltip("Camera on / off"));
        cameraButton.setOnAction(e -> listener.onCameraClicked());

        SVGPath hangUpIcon = new SVGPath();
        hangUpIcon.setContent(HANG_UP_ICON);
        hangUpIcon.getStyleClass().add("call-icon");
        Button leaveButton = new Button();
        leaveButton.setGraphic(hangUpIcon);
        leaveButton.getStyleClass().addAll("call-button", "hangup");
        leaveButton.setTooltip(new Tooltip("Leave the call"));
        leaveButton.setOnAction(e -> listener.onLeaveClicked());

        HBox controls = new HBox(16, micButton, cameraButton, leaveButton);
        controls.setAlignment(Pos.CENTER);
        controls.getStyleClass().add("call-controls");

        BorderPane root = new BorderPane();
        root.getStyleClass().add("call-root");
        root.setCenter(scroll);
        root.setBottom(controls);

        Scene scene = new Scene(root, 780, 460);
        scene.getStylesheets().add(CallWindow.class.getResource("call.css").toExternalForm());
        stage.setScene(scene);
        stage.setMinWidth(300);
        stage.setMinHeight(300);
        // closing the window leaves the call
        stage.setOnCloseRequest(e -> {
            e.consume();
            listener.onLeaveClicked();
        });

        setMuted(false);
        setCameraOn(false);
        addParticipant(localId, localName + " (you)");
    }

    public void show() {
        stage.show();
        stage.toFront();
    }

    public void close() {
        stage.close();
    }

    public void addParticipant(String id, String name) {
        if (tiles.containsKey(id)) {
            return;
        }
        Tile tile = new Tile(name);
        tiles.put(id, tile);
        grid.getChildren().add(tile.root);
        updateTitle();
    }

    public void removeParticipant(String id) {
        Tile tile = tiles.remove(id);
        if (tile != null) {
            grid.getChildren().remove(tile.root);
            updateTitle();
        }
    }

    public void setParticipantCamera(String id, boolean on) {
        Tile tile = tiles.get(id);
        if (tile != null) {
            tile.setVideoVisible(on);
        }
    }

    /** Shows a received JPEG frame. Safe to call from any thread. */
    public void showFrame(String id, byte[] jpeg) {
        Tile tile = tiles.get(id);
        if (tile != null) {
            tile.offerFrame(jpeg);
        }
    }

    public void setMuted(boolean muted) {
        micIcon.setContent(muted ? MIC_OFF_ICON : MIC_ON_ICON);
        toggleStyle(micButton, "muted", muted);
    }

    /** Updates the camera button and the tile of this user. */
    public void setCameraOn(boolean on) {
        cameraIcon.setContent(on ? CAMERA_ON_ICON : CAMERA_OFF_ICON);
        toggleStyle(cameraButton, "active", on);
        setParticipantCamera(localId, on);
    }

    private void updateTitle() {
        stage.setTitle("Call - " + tiles.size() + (tiles.size() == 1 ? " person" : " people"));
    }

    private static void toggleStyle(Button button, String styleClass, boolean on) {
        button.getStyleClass().remove(styleClass);
        if (on) {
            button.getStyleClass().add(styleClass);
        }
    }

    private static class Tile {
        final StackPane root = new StackPane();
        final ImageView view = new ImageView();
        // Frames can arrive faster than the screen can draw them. Only the newest one is kept,
        // and at most one drawing task is waiting on the JavaFX thread at a time.
        private final AtomicReference<byte[]> pending = new AtomicReference<>();
        private final AtomicBoolean drawScheduled = new AtomicBoolean();
        private final Label avatar;

        Tile(String name) {
            root.getStyleClass().add("call-tile");
            root.setPrefSize(TILE_WIDTH, TILE_HEIGHT);
            root.setMinSize(TILE_WIDTH, TILE_HEIGHT);
            root.setMaxSize(TILE_WIDTH, TILE_HEIGHT);
            Rectangle roundedCorners = new Rectangle(TILE_WIDTH, TILE_HEIGHT);
            roundedCorners.setArcWidth(24);
            roundedCorners.setArcHeight(24);
            root.setClip(roundedCorners);

            view.setFitWidth(TILE_WIDTH);
            view.setFitHeight(TILE_HEIGHT);
            view.setPreserveRatio(true);
            view.setVisible(false);

            String initial = name.isBlank() ? "?" : name.substring(0, 1).toUpperCase();
            avatar = new Label(initial);
            avatar.getStyleClass().add("call-avatar");

            Label nameLabel = new Label(name);
            nameLabel.getStyleClass().add("call-name");
            StackPane.setAlignment(nameLabel, Pos.BOTTOM_LEFT);
            StackPane.setMargin(nameLabel, new Insets(0, 0, 8, 8));

            root.getChildren().addAll(avatar, view, nameLabel);
        }

        void setVideoVisible(boolean on) {
            view.setVisible(on);
            avatar.setVisible(!on);
            if (!on) {
                view.setImage(null);
                pending.set(null);
            }
        }

        void offerFrame(byte[] jpeg) {
            pending.set(jpeg);
            if (drawScheduled.compareAndSet(false, true)) {
                Platform.runLater(this::draw);
            }
        }

        private void draw() {
            drawScheduled.set(false);
            byte[] jpeg = pending.getAndSet(null);
            if (jpeg == null) {
                return;
            }
            Image image = new Image(new ByteArrayInputStream(jpeg));
            if (!image.isError()) {
                view.setImage(image);
                // a frame arriving means the camera is on, even if the "camera on" message is still on its way
                view.setVisible(true);
                avatar.setVisible(false);
            }
        }
    }
}
