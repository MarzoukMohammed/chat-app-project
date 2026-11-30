package chatApp.messages;


import Server.Client;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import java.io.File;
import java.io.IOException;
import java.io.Serial;
import java.nio.file.Files;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;


public class FileMessage extends AbstractMessage {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final long MAX_SIZE = 10L * 1024 * 1024; // 10 MB

    private final String fileName;
    private final byte[] data;

    public FileMessage(Instant _sent_at, Client client, String fileName, byte[] data) {
        super(_sent_at, client);
        this.fileName = fileName;
        this.data = data;
    }

    @Override
    public VBox getMessage(Client viewer) {
        Label senderLabel = new Label(client.getUsername());
        senderLabel.getStyleClass().add("sender");

        Label nameLabel = new Label(fileName);
        nameLabel.getStyleClass().add("file-name");

        Label sizeLabel = new Label(formatSize(data.length));
        sizeLabel.getStyleClass().add("file-size");

        Button saveButton = new Button("Save");
        saveButton.getStyleClass().add("file-save-button");
        saveButton.setOnAction(e -> save(saveButton));

        VBox info = new VBox(2, nameLabel, sizeLabel);
        HBox row = new HBox(10, info, saveButton);
        row.setAlignment(Pos.CENTER_LEFT);


        Label time = new Label(sentAt.atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("hh:mm a")));
        time.setStyle("-fx-font-size: 10px;");

        VBox message = new VBox(4, senderLabel, row, time);
        message.getStyleClass().addAll(
                "message",
                client.getId().equals(viewer.getId()) ? "message-sent" : "message-received"
        );
        return message;
    }

    private void save(Button button) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save file");
        chooser.setInitialFileName(fileName);
        File target = chooser.showSaveDialog(button.getScene().getWindow());
        if (target == null) {
            return;
        }
        try {
            Files.write(target.toPath(), data);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }

    @Override
    public String toString() {
        return "FileMessage : at [" + sentAt + "] by [" + client.getUsername() + "] file [" + fileName + "]";
    }
}