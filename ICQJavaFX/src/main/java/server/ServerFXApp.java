package server;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.*;
import javafx.stage.Stage;

public class ServerFXApp extends Application {

    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("root");
        root.setPadding(new Insets(22));

        VBox mainLayout = new VBox(18);

        HBox header = createHeader();
        HBox content = new HBox(18);

        VBox usersPanel = createListPanel(
                "ONLINE USERS",
                ServerCore.getUsers(),
                260,
                false
        );

        VBox logsPanel = createListPanel(
                "SERVER LOGS",
                ServerCore.getLogs(),
                520,
                true
        );

        VBox sessionsPanel = createListPanel(
                "CHAT SESSIONS",
                ServerCore.getSessions(),
                320,
                false
        );

        HBox.setHgrow(logsPanel, Priority.ALWAYS);

        content.getChildren().addAll(usersPanel, logsPanel, sessionsPanel);
        VBox.setVgrow(content, Priority.ALWAYS);

        mainLayout.getChildren().addAll(header, content);
        VBox.setVgrow(content, Priority.ALWAYS);

        root.setCenter(mainLayout);

        Scene scene = new Scene(root, 1200, 700);
        scene.getStylesheets().add(
                getClass().getResource("/server/server-style.css").toExternalForm()
        );

        stage.setTitle("ICQ Server");
        stage.setScene(scene);
        stage.show();

        ServerCore.startServer();
    }

    private HBox createHeader() {
        HBox header = new HBox();
        header.getStyleClass().add("server-header");
        header.setPadding(new Insets(18, 22, 18, 22));
        header.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(4);

        Label title = new Label("ICQ Server Control Panel");
        title.getStyleClass().add("server-title");

        Label subtitle = new Label("Network synchronization server for all clients");
        subtitle.getStyleClass().add("server-subtitle");

        titleBox.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label status = new Label("● Server online");
        status.getStyleClass().add("server-status");

        header.getChildren().addAll(titleBox, spacer, status);

        return header;
    }

    private VBox createListPanel(
            String titleText,
            javafx.collections.ObservableList<String> items,
            int width,
            boolean logsStyle
    ) {
        VBox panel = new VBox(14);
        panel.getStyleClass().add("server-section");
        panel.setPadding(new Insets(18));
        panel.setPrefWidth(width);

        Label title = new Label(titleText);
        title.getStyleClass().add("section-small-title");

        ListView<String> listView = new ListView<>();
        listView.setItems(items);
        listView.getStyleClass().add("server-list");

        if (logsStyle) {
            listView.getStyleClass().add("logs-list");
        }

        VBox.setVgrow(listView, Priority.ALWAYS);

        panel.getChildren().addAll(title, listView);

        return panel;
    }

    public static void main(String[] args) {
        launch();
    }
}