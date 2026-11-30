package chatApp.messages;


import Server.Client;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import java.io.ByteArrayInputStream;
import java.io.Serial;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class AudioMessage extends AbstractMessage {

    @Serial
    private static final long serialVersionUID = 1L;

    private final byte[] audio;
    private static final String PLAY_ICON = "M8 5v14l11-7z";
    private static final String STOP_ICON = "M6 6h12v12H6z";
    private static final String PAUSE_ICON = "M6 5h4v14H6zm8 0h4v14h-4z";

    public AudioMessage(Instant _sent_at, Client client, byte[] audio) {
        super(_sent_at, client);
        this.audio = audio;
    }

    @Override
    public VBox getMessage(Client viewer) {
        Label senderLabel = new Label(client.getUsername());
        senderLabel.getStyleClass().add("sender");

        SVGPath icon = new SVGPath();
        icon.setContent(PLAY_ICON);
        icon.getStyleClass().add("audio-icon");

        Button playButton = new Button();
        playButton.setGraphic(icon);
        playButton.getStyleClass().add("audio-play-button");

        ProgressBar progress = new ProgressBar(0);
        progress.setPrefWidth(160);
        progress.setPrefHeight(6);
        progress.getStyleClass().add("audio-progress");

        Label duration = new Label(formatDuration());
        duration.getStyleClass().add("audio-duration");

        playButton.setOnAction(e -> play(playButton, icon, progress));

        HBox player = new HBox(10, playButton, progress, duration);
        player.setAlignment(Pos.CENTER_LEFT);


        Label time = new Label(sentAt.atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("hh:mm a")));
        time.setStyle("-fx-font-size: 10px;");

        VBox message = new VBox(4, senderLabel, player, time);
        message.getStyleClass().addAll(
                "message",
                client.getId().equals(viewer.getId()) ? "message-sent" : "message-received"
        );
        return message;
    }




//    private void play(Button button, SVGPath icon, ProgressBar progress) {
//        Object running = button.getProperties().get("clip");
//        if (running instanceof Clip c) {
//            c.stop();
//            return;
//        }
//
//        try {
//            AudioInputStream stream = AudioSystem.getAudioInputStream(new ByteArrayInputStream(audio));
//            Clip clip = AudioSystem.getClip();
//            clip.open(stream);
//            button.getProperties().put("clip", clip);
//            icon.setContent(STOP_ICON);
//
//            Timeline timeline = new Timeline(new KeyFrame(Duration.millis(50), e ->
//                    progress.setProgress((double) clip.getMicrosecondPosition() / clip.getMicrosecondLength())));
//            timeline.setCycleCount(Animation.INDEFINITE);
//            timeline.play();
//
//            clip.addLineListener(event -> {
//                if (event.getType() == LineEvent.Type.STOP) {
//                    clip.close();
//                    Platform.runLater(() -> {
//                        timeline.stop();
//                        progress.setProgress(0);
//                        icon.setContent(PLAY_ICON);
//                        button.getProperties().remove("clip");
//                    });
//                }
//            });
//            clip.start();
//        } catch (Exception e) {
//            e.printStackTrace();
//        }
//    }


    private void play(Button button, SVGPath icon, ProgressBar progress) {
        try {
            Clip clip = (Clip) button.getProperties().get("clip");
            Timeline timeline = (Timeline) button.getProperties().get("timeline");

            if (clip == null) {
                AudioInputStream stream = AudioSystem.getAudioInputStream(new ByteArrayInputStream(audio));
                clip = AudioSystem.getClip();
                clip.open(stream);

                Clip finalClip = clip;
                timeline = new Timeline(new KeyFrame(Duration.millis(50), e ->
                        progress.setProgress((double) finalClip.getMicrosecondPosition() / finalClip.getMicrosecondLength())));
                timeline.setCycleCount(Animation.INDEFINITE);

                Timeline finalTimeline = timeline;
                clip.addLineListener(event -> {
                    if (event.getType() == LineEvent.Type.STOP
                            && finalClip.getMicrosecondPosition() >= finalClip.getMicrosecondLength()) {
                        finalClip.close();
                        Platform.runLater(() -> {
                            finalTimeline.stop();
                            progress.setProgress(0);
                            icon.setContent(PLAY_ICON);
                            button.getProperties().remove("clip");
                            button.getProperties().remove("timeline");
                        });
                    }
                });

                button.getProperties().put("clip", clip);
                button.getProperties().put("timeline", timeline);
            }

            if (clip.isRunning()) {
                clip.stop();
                timeline.stop();
                icon.setContent(PLAY_ICON);
            } else {
                clip.start();
                timeline.play();
                icon.setContent(PAUSE_ICON);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    private String formatDuration() {
        try (AudioInputStream stream = AudioSystem.getAudioInputStream(new ByteArrayInputStream(audio))) {
            long seconds = Math.round(stream.getFrameLength() / stream.getFormat().getFrameRate());
            return String.format("%d:%02d", seconds / 60, seconds % 60);
        } catch (Exception e) {
            return "0:00";
        }
    }

    @Override
    public String toString() {
        return "AudioMessage : at [" + sentAt + "] by [" + client.getUsername() + "] size [" + audio.length + " bytes]";
    }
}