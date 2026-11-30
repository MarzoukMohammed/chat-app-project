module org.example.progparallelgui {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;

    requires org.controlsfx.controls;
    requires com.dlsc.formsfx;
    requires net.synedra.validatorfx;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.bootstrapfx.core;
    requires eu.hansolo.tilesfx;
    requires com.almasb.fxgl.all;
    requires java.prefs;
    requires java.desktop;
    requires webcam.capture;
    requires java.net.http;

    opens org.example.progparallelgui to javafx.fxml;
    exports org.example.progparallelgui;

    opens chatApp to javafx.fxml;
    exports chatApp;

    opens emojione.fx to javafx.fxml;
    exports emojione.fx;
}