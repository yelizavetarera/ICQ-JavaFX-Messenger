module com.example.icqjavafx {
    requires javafx.controls;
    requires javafx.fxml;
    requires org.controlsfx.controls;
    requires java.desktop;

    exports client;
    exports server;
    exports protocol;
}