package client;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.scene.text.Text;
import javafx.scene.shape.SVGPath;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Base64;
import javafx.scene.shape.Circle;
import java.io.IOException;
import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javafx.scene.Node;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javafx.scene.layout.ColumnConstraints;
import javafx.geometry.HPos;
import javafx.scene.shape.Circle;
import protocol.XMLProtocol;

public class ClientFXApp extends Application {

    private String userName;
    private String avatarPath;
    private ImageView avatarPreview;
    private ClientConnection connection;

    private VBox usersBox;
    private VBox messagesBox;

    private Label activeChatLabel;
    private Label accountNameLabel;
    private Label chatsCountLabel;
    private Label unreadCountLabel;

    private TextField messageField;
    private TextField searchField;
    private Button voiceButton;

    private String selectedUser;
    private String currentUsers = "";
    private Map<String, List<Node>> chatHistory = new HashMap<>();
    private Map<String, String> lastMessages = new HashMap<>();
    private Map<String, Integer> unreadMessages = new HashMap<>();

    private TargetDataLine microphoneLine;
    private ByteArrayOutputStream voiceOutputStream;
    private boolean isRecording = false;
    private Clip currentVoiceClip;

    @Override
    public void start(Stage stage) {
        userName = askUserName();

        BorderPane root = new BorderPane();

        root.getStyleClass().add("root");

        root.setLeft(createLeftPanel());
        root.setCenter(createChatPanel());
        root.setRight(createRightPanel());

        Scene scene = new Scene(root, 1150, 720);
        scene.getStylesheets().add(
                getClass().getResource("/client/client-style.css").toExternalForm()
        );

        stage.setTitle("ICQ Messenger");
        stage.setScene(scene);
        stage.show();

        connectToServer();
    }

    private String askUserName() {
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Login");

        DialogPane dialogPane = dialog.getDialogPane();
        dialogPane.getStylesheets().add(
                getClass().getResource("/client/client-style.css").toExternalForm()
        );
        dialogPane.getStyleClass().add("login-dialog");

        VBox content = new VBox(18);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(25));

        Label title = new Label("Welcome to ICQ Messenger");
        title.getStyleClass().add("login-title");

        StackPane avatarCircle = new StackPane();
        avatarCircle.getStyleClass().add("login-avatar");

        Label avatarLetter = new Label("?");
        avatarLetter.getStyleClass().add("login-avatar-letter");

        avatarPreview = new ImageView();
        avatarPreview.setFitWidth(90);
        avatarPreview.setFitHeight(90);
        avatarPreview.setPreserveRatio(false);

        Circle avatarClip = new Circle(45, 45, 45);
        avatarPreview.setClip(avatarClip);

        avatarCircle.getChildren().addAll(avatarLetter);

        Button chooseAvatarButton = new Button("Choose avatar");
        chooseAvatarButton.getStyleClass().add("login-secondary-button");

        TextField nameField = new TextField();
        nameField.setPromptText("Enter your name");
        nameField.getStyleClass().add("login-field");

        Button continueButton = new Button("Continue");
        continueButton.getStyleClass().add("login-main-button");

        chooseAvatarButton.setOnAction(e -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Choose avatar");

            fileChooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter(
                            "Images",
                            "*.png",
                            "*.jpg",
                            "*.jpeg"
                    )
            );

            File file = fileChooser.showOpenDialog(null);

            if (file != null) {
                avatarPath = file.toURI().toString();

                Image image = new Image(avatarPath);
                avatarPreview.setImage(image);

                avatarCircle.getChildren().clear();
                avatarCircle.getChildren().add(avatarPreview);
            }
        });

        continueButton.setOnAction(e -> {
            if (!nameField.getText().trim().isEmpty()) {
                dialog.setResult(nameField.getText().trim());
                dialog.close();
            }
        });

        content.getChildren().addAll(
                title,
                avatarCircle,
                chooseAvatarButton,
                nameField,
                continueButton
        );

        dialogPane.setContent(content);
        dialogPane.getButtonTypes().clear();

        return dialog.showAndWait().orElse("User");
    }

    private VBox createLeftPanel() {
        VBox panel = new VBox(18);
        panel.getStyleClass().add("left-panel");
        panel.setPadding(new Insets(24));
        panel.setPrefWidth(280);

        Label title = new Label("Chats");
        title.getStyleClass().add("section-title");

        searchField = new TextField();
        searchField.setPromptText("Search...");
        searchField.getStyleClass().add("search-field");

        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            renderUserList(currentUsers, newValue);
        });


        usersBox = new VBox(10);

        ScrollPane scrollPane = new ScrollPane(usersBox);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("transparent-scroll");

        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        panel.getChildren().addAll(title, searchField, scrollPane);

        return panel;
    }

    private BorderPane createChatPanel() {
        BorderPane panel = new BorderPane();
        panel.getStyleClass().add("chat-panel");
        panel.setPadding(new Insets(24, 0, 24, 0));

        HBox header = new HBox();
        header.getStyleClass().add("chat-header");
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(18, 24, 18, 24));

        VBox titleBox = new VBox(4);

        activeChatLabel = new Label("Select a chat");
        activeChatLabel.getStyleClass().add("chat-title");

        Label status = new Label("Choose user from the left panel");
        status.getStyleClass().add("chat-status");

        titleBox.getChildren().addAll(activeChatLabel, status);
        header.getChildren().add(titleBox);

        messagesBox = new VBox(12);
        messagesBox.setPadding(new Insets(20));

        ScrollPane messagesScroll = new ScrollPane(messagesBox);
        messagesScroll.setFitToWidth(true);
        messagesScroll.getStyleClass().add("messages-scroll");

        HBox inputPanel = new HBox(12);
        inputPanel.getStyleClass().add("input-panel");
        inputPanel.setAlignment(Pos.CENTER);


        Button attachButton = new Button();
        attachButton.getStyleClass().add("icon-button");

        SVGPath clipIcon = new SVGPath();

        clipIcon.setContent(
                "M496.108,203.908c-8.331-8.328-21.835-8.328-30.165,0L233.58,437.274c-41.656,41.661-109.197,41.666-150.859,0.011s-41.666-109.197-0.011-150.859L307.756,60.463c25.193-24.792,65.715-24.467,90.507,0.726c24.507,24.904,24.512,64.86,0.011,89.77L173.228,376.922c-8.433,8.078-21.733,8.078-30.165,0c-8.328-8.331-8.328-21.835,0-30.165l200.363-201.28c8.185-8.475,7.951-21.98-0.524-30.165c-8.267-7.985-21.374-7.985-29.641,0l-200.363,201.28c-24.996,24.991-24.999,65.514-0.008,90.51c0.003,0.003,0.005,0.005,0.008,0.008c25.331,24.172,65.186,24.172,90.517,0l225.024-225.984c41.122-42.183,40.261-109.715-1.922-150.837C385.087-10.1,319.014-10.095,277.591,30.298L52.545,256.26c-58.321,58.321-58.321,152.879,0,211.2s152.879,58.321,211.2,0l232.363-233.301c8.353-8.309,8.39-21.816,0.081-30.17C496.162,203.962,496.135,203.935,496.108,203.908z"
        );

        clipIcon.getStyleClass().add("svg-icon");
        clipIcon.setScaleX(0.035);
        clipIcon.setScaleY(0.035);

        StackPane iconWrapper = new StackPane(clipIcon);
        iconWrapper.setPrefSize(22, 22);
        iconWrapper.setMinSize(22, 22);
        iconWrapper.setMaxSize(22, 22);

        attachButton.setGraphic(iconWrapper);

        voiceButton = new Button();
        voiceButton.getStyleClass().add("icon-button");
        voiceButton.setGraphic(createMicIcon());

        SVGPath micIcon = new SVGPath();
        micIcon.setContent(
                "M12 14c1.66 0 3-1.34 3-3V5c0-1.66-1.34-3-3-3S9 3.34 9 5v6c0 1.66 1.34 3 3 3z M17.3 11c0 3-2.54 5.1-5.3 5.1S6.7 14 6.7 11H5c0 3.41 2.72 6.23 6 6.72V21h2v-3.28c3.28-.49 6-3.31 6-6.72h-1.7z"
        );
        micIcon.getStyleClass().add("svg-icon");
        micIcon.setScaleX(0.9);
        micIcon.setScaleY(0.9);

        StackPane micWrapper = new StackPane(micIcon);
        micWrapper.setPrefSize(22, 22);
        micWrapper.setMinSize(22, 22);
        micWrapper.setMaxSize(22, 22);

        voiceButton.setGraphic(micWrapper);
        voiceButton.setOnAction(e -> toggleVoiceRecording());


        messageField = new TextField();
        messageField.setPromptText("Type a message...");
        messageField.getStyleClass().add("message-field");
        HBox.setHgrow(messageField, Priority.ALWAYS);

        Button sendButton = new Button("Send");
        sendButton.getStyleClass().add("send-button");

        attachButton.setOnAction(e -> attachImage());
        sendButton.setOnAction(e -> sendMessage());
        messageField.setOnAction(e -> sendMessage());

        inputPanel.getChildren().addAll(attachButton, voiceButton, messageField, sendButton);

        panel.setTop(header);
        panel.setCenter(messagesScroll);
        panel.setBottom(inputPanel);

        return panel;
    }

    private VBox createRightPanel() {
        VBox panel = new VBox(20);
        panel.getStyleClass().add("right-panel");
        panel.setPadding(new Insets(22));
        panel.setPrefWidth(280);

        Label accountTitle = new Label("YOUR ACCOUNT");
        accountTitle.getStyleClass().add("right-section-title");

        HBox accountCard = new HBox(14);
        accountCard.getStyleClass().add("profile-card");
        accountCard.setAlignment(Pos.CENTER_LEFT);
        accountCard.setPadding(new Insets(18));

        StackPane avatar = createAccountAvatar(userName);

        VBox accountText = new VBox(5);

        accountNameLabel = new Label(userName);
        accountNameLabel.getStyleClass().add("profile-name");

        Label active = new Label("Active");
        active.getStyleClass().add("profile-status");

        accountText.getChildren().addAll(accountNameLabel, active);

        accountCard.getChildren().addAll(avatar, accountText);

        Separator separator1 = new Separator();
        separator1.getStyleClass().add("right-separator");

        Label infoTitle = new Label("INFO");
        infoTitle.getStyleClass().add("right-section-title");

        GridPane infoCard = new GridPane();
        infoCard.getStyleClass().add("info-card");
        infoCard.setPadding(new Insets(18));
        infoCard.setHgap(25);
        infoCard.setVgap(14);
        ColumnConstraints leftColumn = new ColumnConstraints();
        leftColumn.setPercentWidth(60);

        ColumnConstraints rightColumn = new ColumnConstraints();
        rightColumn.setPercentWidth(40);
        rightColumn.setHalignment(javafx.geometry.HPos.RIGHT);

        infoCard.getColumnConstraints().addAll(leftColumn, rightColumn);

        Label statusLabel = new Label("Status");
        statusLabel.getStyleClass().add("info-label");

        Label statusValue = new Label("Online");
        statusValue.getStyleClass().add("info-value");

        Label chatsLabel = new Label("Chats");
        chatsLabel.getStyleClass().add("info-label");

        chatsCountLabel = new Label("0");
        chatsCountLabel.getStyleClass().add("info-value");

        Label unreadLabel = new Label("Unread");
        unreadLabel.getStyleClass().add("info-label");

        unreadCountLabel = new Label("0");
        unreadCountLabel.getStyleClass().add("info-value");

        infoCard.add(statusLabel, 0, 0);
        infoCard.add(statusValue, 1, 0);

        infoCard.add(chatsLabel, 0, 1);
        infoCard.add(chatsCountLabel, 1, 1);

        infoCard.add(unreadLabel, 0, 2);
        infoCard.add(unreadCountLabel, 1, 2);

        Label menuTitle = new Label("MENU");
        menuTitle.getStyleClass().add("right-section-title");

        Button profileButton = new Button("Profile");
        profileButton.getStyleClass().add("right-menu-button");

        Button signOutButton = new Button("Sign out");
        signOutButton.getStyleClass().add("sign-out-button");

        signOutButton.setOnAction(e -> {
            if (connection != null) {
                connection.disconnect();
            }
            System.exit(0);
        });

        panel.getChildren().addAll(
                accountTitle,
                accountCard,
                separator1,
                infoTitle,
                infoCard,
                menuTitle,
                profileButton,
                signOutButton
        );

        return panel;
    }

    private void connectToServer() {
        connection = new ClientConnection(userName, avatarPath, this);

        try {
            connection.connect();
            addSystemMessage("Connected to server as " + userName);
        } catch (IOException e) {
            addSystemMessage("Cannot connect to server.");
        }
    }

    private void attachImage() {
        if (selectedUser == null) {
            addSystemMessage("Select user before sending image.");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Choose image");

        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Images",
                        "*.png",
                        "*.jpg",
                        "*.jpeg"
                )
        );

        File file = fileChooser.showOpenDialog(null);

        if (file == null) {
            return;
        }

        try {
            byte[] fileBytes = Files.readAllBytes(file.toPath());
            String base64Data = Base64.getEncoder().encodeToString(fileBytes);

            connection.sendImageMessage(
                    selectedUser,
                    file.getName(),
                    base64Data
            );

            addImageMessage(fileBytes, true);

        } catch (IOException e) {
            addSystemMessage("Cannot send image.");
        }
    }

    private void addImageMessage(byte[] imageBytes, boolean myMessage) {
        Image image = new Image(new java.io.ByteArrayInputStream(imageBytes));

        ImageView imageView = new ImageView(image);
        imageView.setFitWidth(260);
        imageView.setPreserveRatio(true);

        imageView.getStyleClass().add("image-message");

        HBox row = new HBox(imageView);
        row.setAlignment(myMessage ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);

        messagesBox.getChildren().add(row);
    }

    private void sendMessage() {
        String text = messageField.getText();

        if (selectedUser == null || text.isEmpty()) {
            addSystemMessage("Select user and enter message.");
            return;
        }

        connection.sendPrivateMessage(selectedUser, text);
        lastMessages.put(selectedUser, text);
        unreadMessages.put(selectedUser, 0);
        renderUserList(currentUsers, searchField == null ? "" : searchField.getText());
        updateRightPanelInfo();

        addMyMessage(text);

        messageField.clear();
    }

    public void updateUserList(String users) {
        currentUsers = users;

        String query = "";

        if (searchField != null) {
            query = searchField.getText();
        }

        renderUserList(users, query);
    }

    private HBox createUserCard(String user, String avatarPath) {
        HBox card = new HBox(12);
        card.getStyleClass().add("chat-user-card");
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(12));

        StackPane avatarWrapper = createUserAvatar(user, avatarPath, 50);

        VBox textBox = new VBox(4);

        Label nameLabel = new Label(user);
        nameLabel.getStyleClass().add("chat-user-name");

        String lastMessage = lastMessages.getOrDefault(user, "Online now");

        Label lastMessageLabel = new Label(lastMessage);
        lastMessageLabel.getStyleClass().add("chat-last-message");

        textBox.getChildren().addAll(nameLabel, lastMessageLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        VBox rightBox = new VBox(6);
        rightBox.setAlignment(Pos.CENTER_RIGHT);

        Label timeLabel = new Label("now");
        timeLabel.getStyleClass().add("chat-time");

        rightBox.getChildren().add(timeLabel);

        int unreadCount = unreadMessages.getOrDefault(user, 0);

        if (unreadCount > 0) {
            Label unreadBadge = new Label(String.valueOf(unreadCount));
            unreadBadge.getStyleClass().add("unread-badge");
            rightBox.getChildren().add(unreadBadge);
        }

        card.getChildren().addAll(avatarWrapper, textBox, spacer, rightBox);
        return card;
    }

    private String getInitials(String name) {
        if (name == null || name.isEmpty()) {
            return "?";
        }

        String[] parts = name.trim().split("\\s+");

        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase();
        }

        return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase();
    }

    public void addReceivedMessage(String message) {
        if (message.contains("<type>voice</type>")) {
            String data = XMLProtocol.getData(message);

            byte[] audioBytes = Base64.getDecoder().decode(data);

            addVoiceMessage(audioBytes, false);
            return;
        }
        if (message.contains("<type>image</type>")) {
            String data = XMLProtocol.getData(message);

            byte[] imageBytes = Base64.getDecoder().decode(data);

            addImageMessage(imageBytes, false);
            return;
        }

        if (message.contains("<type>private</type>")) {
            String from = XMLProtocol.getFrom(message);
            String text = XMLProtocol.getText(message);

            lastMessages.put(from, text);

            if (!from.equals(selectedUser)) {
                unreadMessages.put(from, unreadMessages.getOrDefault(from, 0) + 1);
            }

            renderUserList(currentUsers, searchField == null ? "" : searchField.getText());
            updateRightPanelInfo();

            addMessageBubble(text, false, from);
            return;
        }

        addMessageBubble(message, false);
    }

    private void addMyMessage(String message) {
        addMessageBubble(message, true);
    }

    public void addSystemMessage(String message) {
        Label label = new Label(message);
        label.getStyleClass().add("system-message");

        HBox row = new HBox(label);
        row.setAlignment(Pos.CENTER);

        messagesBox.getChildren().add(row);
    }


    private void addMessageBubble(String message, boolean myMessage) {
        addMessageBubble(message, myMessage, myMessage ? selectedUser : null);
    }

    private void addMessageBubble(String message, boolean myMessage, String senderName) {
        Label bubble = new Label(message);
        bubble.setWrapText(true);
        bubble.setMaxWidth(420);

        bubble.getStyleClass().add(myMessage ? "my-message" : "received-message");

        Label timeLabel = new Label(getCurrentTime());
        timeLabel.getStyleClass().add("message-time");

        VBox messageBlock = new VBox(4);
        messageBlock.setAlignment(myMessage ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        messageBlock.getChildren().addAll(bubble, timeLabel);

        HBox row = new HBox(10);
        row.setAlignment(myMessage ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);

        if (myMessage) {
            row.getChildren().add(messageBlock);
            saveMessageToChat(selectedUser, row);
        } else {
            StackPane avatar = createSmallAvatar(senderName);
            row.getChildren().addAll(avatar, messageBlock);
            saveMessageToChat(senderName, row);
        }
    }

    private void clearMessages() {
        messagesBox.getChildren().clear();
    }

    @Override
    public void stop() {
        if (connection != null) {
            connection.disconnect();
        }
    }

    public static void main(String[] args) {
        launch();
    }

    private void toggleVoiceRecording() {
        if (selectedUser == null) {
            addSystemMessage("Select user before recording voice message.");
            return;
        }

        if (!isRecording) {
            startVoiceRecording();
        } else {
            stopVoiceRecording();
        }
    }

    private void startVoiceRecording() {
        try {
            AudioFormat format = new AudioFormat(
                    16000,
                    16,
                    1,
                    true,
                    true
            );

            DataLine.Info info = new DataLine.Info(
                    TargetDataLine.class,
                    format
            );

            if (!AudioSystem.isLineSupported(info)) {
                addSystemMessage("Microphone is not supported.");
                return;
            }

            microphoneLine = (TargetDataLine) AudioSystem.getLine(info);
            microphoneLine.open(format);
            microphoneLine.start();

            voiceOutputStream = new ByteArrayOutputStream();
            isRecording = true;

            voiceButton.setGraphic(createStopIcon());

            voiceButton.getStyleClass().add("recording-button");

            addSystemMessage("Recording voice message...");

            Thread recordingThread = new Thread(() -> {
                byte[] buffer = new byte[4096];

                while (isRecording) {
                    int bytesRead = microphoneLine.read(buffer, 0, buffer.length);
                    voiceOutputStream.write(buffer, 0, bytesRead);
                }
            });

            recordingThread.setDaemon(true);
            recordingThread.start();

        } catch (LineUnavailableException e) {
            addSystemMessage("Cannot access microphone.");
        }
    }

    private void stopVoiceRecording() {
        try {
            isRecording = false;

            voiceButton.setGraphic(createMicIcon());

            voiceButton.getStyleClass().remove("recording-button");

            microphoneLine.stop();
            microphoneLine.close();

            byte[] audioData = voiceOutputStream.toByteArray();

            AudioFormat format = new AudioFormat(
                    16000,
                    16,
                    1,
                    true,
                    true
            );

            ByteArrayInputStream byteInputStream =
                    new ByteArrayInputStream(audioData);

            AudioInputStream audioInputStream =
                    new AudioInputStream(
                            byteInputStream,
                            format,
                            audioData.length / format.getFrameSize()
                    );

            ByteArrayOutputStream wavOutputStream =
                    new ByteArrayOutputStream();

            AudioSystem.write(
                    audioInputStream,
                    AudioFileFormat.Type.WAVE,
                    wavOutputStream
            );

            byte[] wavBytes = wavOutputStream.toByteArray();

            String base64Data = Base64.getEncoder().encodeToString(wavBytes);

            connection.sendVoiceMessage(
                    selectedUser,
                    "voice.wav",
                    base64Data
            );

            addVoiceMessage(wavBytes, true);

        } catch (IOException e) {
            addSystemMessage("Cannot send voice message.");
        }
    }

    private void addVoiceMessage(byte[] audioBytes, boolean myMessage) {
        HBox voiceContainer = new HBox(10);

        voiceContainer.getStyleClass().add(
                myMessage ? "my-voice-message" : "received-voice-message"
        );

        voiceContainer.setAlignment(Pos.CENTER_LEFT);

        Button playButton = new Button("Play");
        playButton.getStyleClass().add("voice-play-button");

        HBox waveBox = new HBox(3);
        waveBox.setAlignment(Pos.CENTER);

        int[] heights = {8, 14, 20, 12, 18, 10, 22, 15, 9, 17};

        for (int height : heights) {
            Region bar = new Region();
            bar.getStyleClass().add("voice-wave-bar");
            bar.setPrefSize(4, height);
            waveBox.getChildren().add(bar);
        }

        Label durationLabel = new Label(getVoiceDuration(audioBytes));
        durationLabel.getStyleClass().add("voice-duration");

        playButton.setOnAction(e -> {
            if (currentVoiceClip != null && currentVoiceClip.isRunning()) {
                currentVoiceClip.stop();
                currentVoiceClip.close();
                currentVoiceClip = null;
                playButton.setText("Play");
                return;
            }

            playButton.setText("Stop");
            playVoice(audioBytes, playButton);
        });

        voiceContainer.getChildren().addAll(playButton, waveBox, durationLabel);

        HBox row = new HBox(voiceContainer);
        row.setAlignment(myMessage ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);

        messagesBox.getChildren().add(row);
    }

    private void playVoice(byte[] audioBytes, Button playButton) {
        try {
            if (currentVoiceClip != null) {
                currentVoiceClip.stop();
                currentVoiceClip.close();
            }

            ByteArrayInputStream byteInputStream =
                    new ByteArrayInputStream(audioBytes);

            AudioInputStream audioInputStream =
                    AudioSystem.getAudioInputStream(byteInputStream);

            Clip clip = AudioSystem.getClip();
            clip.open(audioInputStream);

            currentVoiceClip = clip;

            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    javafx.application.Platform.runLater(() -> {
                        playButton.setText("Play");

                        if (currentVoiceClip != null) {
                            currentVoiceClip.close();
                            currentVoiceClip = null;
                        }
                    });
                }
            });

            clip.start();

        } catch (Exception e) {
            addSystemMessage("Cannot play voice message.");
        }
    }

    private StackPane createMicIcon() {

        SVGPath micIcon = new SVGPath();

        micIcon.setContent(
                "M12 14c1.66 0 3-1.34 3-3V5c0-1.66-1.34-3-3-3S9 3.34 9 5v6c0 1.66 1.34 3 3 3z M17.3 11c0 3-2.54 5.1-5.3 5.1S6.7 14 6.7 11H5c0 3.41 2.72 6.23 6 6.72V21h2v-3.28c3.28-.49 6-3.31 6-6.72h-1.7z"
        );

        micIcon.getStyleClass().add("svg-icon");

        StackPane wrapper = new StackPane(micIcon);

        wrapper.setPrefSize(22, 22);

        return wrapper;
    }

    private StackPane createStopIcon() {

        SVGPath stopIcon = new SVGPath();

        stopIcon.setContent(
                "M6 6 H18 V18 H6 Z"
        );

        stopIcon.getStyleClass().add("svg-icon");

        StackPane wrapper = new StackPane(stopIcon);

        wrapper.setPrefSize(18, 18);

        return wrapper;
    }

    private String getVoiceDuration(byte[] audioBytes) {
        try {
            ByteArrayInputStream byteInputStream =
                    new ByteArrayInputStream(audioBytes);

            AudioInputStream audioInputStream =
                    AudioSystem.getAudioInputStream(byteInputStream);

            AudioFormat format = audioInputStream.getFormat();
            long frames = audioInputStream.getFrameLength();

            double durationInSeconds =
                    frames / format.getFrameRate();

            int seconds = (int) Math.round(durationInSeconds);

            return "0:" + String.format("%02d", seconds);

        } catch (Exception e) {
            return "0:00";
        }
    }

    private String getCurrentTime() {
        return LocalTime.now().format(
                DateTimeFormatter.ofPattern("HH:mm")
        );
    }

    private StackPane createSmallAvatar(String name) {
        StackPane avatar = new StackPane();
        avatar.getStyleClass().add("small-avatar");
        avatar.setStyle(
                "-fx-background-color: linear-gradient(to right bottom, "
                        + getAvatarGradient(name) +
                        "); -fx-background-radius: 14;"
        );

        Label initials = new Label(getInitials(name));
        initials.getStyleClass().add("small-avatar-text");

        avatar.getChildren().add(initials);

        return avatar;
    }

    private String getAvatarGradient(String name) {
        String[] gradients = {
                "#fb923c, #ec4899",
                "#3b82f6, #8b5cf6",
                "#10b981, #06b6d4",
                "#f59e0b, #ef4444",
                "#6366f1, #a855f7",
                "#14b8a6, #22c55e"
        };

        int index = Math.abs(name.hashCode()) % gradients.length;
        return gradients[index];
    }

    private void showChatHistory(String chatUser) {
        chatHistory.putIfAbsent(chatUser, new ArrayList<>());

        messagesBox.getChildren().clear();

        List<Node> history = chatHistory.get(chatUser);

        if (history != null) {
            messagesBox.getChildren().addAll(history);
        } else {
            addSystemMessage("Chat with " + chatUser);
        }

        updateRightPanelInfo();
    }

    private void saveMessageToChat(String chatUser, Node messageNode) {
        chatHistory.putIfAbsent(chatUser, new ArrayList<>());
        chatHistory.get(chatUser).add(messageNode);

        if (chatUser.equals(selectedUser)) {
            messagesBox.getChildren().add(messageNode);
        }
    }

    private StackPane createAccountAvatar(String name) {
        StackPane avatar = new StackPane();
        avatar.getStyleClass().add("account-avatar");

        if (avatarPath != null) {
            Image image = new Image(avatarPath);

            ImageView imageView = new ImageView(image);
            imageView.setFitWidth(56);
            imageView.setFitHeight(56);
            imageView.setPreserveRatio(false);

            Circle clip = new Circle(28, 28, 28);
            imageView.setClip(clip);

            avatar.getChildren().add(imageView);

        } else {
            avatar.setStyle(
                    "-fx-background-color: linear-gradient(to right bottom, "
                            + getAvatarGradient(name)
                            + "); -fx-background-radius: 18;"
            );

            Label initials = new Label(getInitials(name));
            initials.getStyleClass().add("account-avatar-text");

            avatar.getChildren().add(initials);
        }

        Circle onlineDot = new Circle(5);
        onlineDot.getStyleClass().add("online-dot");

        avatar.getChildren().add(onlineDot);
        StackPane.setAlignment(onlineDot, Pos.BOTTOM_RIGHT);

        return avatar;
    }

    private void renderUserList(String users, String query) {
        usersBox.getChildren().clear();

        String[] userArray = users.split(",");

        String searchText = query == null ? "" : query.toLowerCase().trim();

        for (String item : userArray) {
            if (item.isEmpty()) {
                continue;
            }

            String[] parts = item.split("\\|", 2);

            String user = parts[0];
            String avatar = parts.length > 1 ? parts[1] : "NO_AVATAR";

            if (user.equals(userName)) {
                continue;
            }

            if (!searchText.isEmpty()
                    && !user.toLowerCase().contains(searchText)) {
                continue;
            }

            HBox userCard = createUserCard(user, avatar);

            userCard.setOnMouseClicked(e -> {
                if (user.equals(selectedUser)) {
                    return;
                }

                selectedUser = user;
                activeChatLabel.setText(user);

                unreadMessages.put(user, 0);
                renderUserList(currentUsers, searchField == null ? "" : searchField.getText());

                showChatHistory(user);
            });

            usersBox.getChildren().add(userCard);
        }
    }

    private StackPane createUserAvatar(String name, String avatarPath, int size) {
        StackPane avatar = new StackPane();

        avatar.setMinSize(size, size);
        avatar.setMaxSize(size, size);
        avatar.setPrefSize(size, size);

        if (avatarPath != null && !avatarPath.equals("NO_AVATAR")) {
            Image image = new Image(avatarPath);

            ImageView imageView = new ImageView(image);
            imageView.setFitWidth(size);
            imageView.setFitHeight(size);
            imageView.setPreserveRatio(false);

            Circle clip = new Circle(size / 2.0, size / 2.0, size / 2.0);
            imageView.setClip(clip);

            avatar.getChildren().add(imageView);

        } else {
            StackPane colorAvatar = new StackPane();

            colorAvatar.setMinSize(size, size);
            colorAvatar.setMaxSize(size, size);
            colorAvatar.setPrefSize(size, size);

            colorAvatar.setStyle(
                    "-fx-background-color: linear-gradient(to right bottom, "
                            + getAvatarGradient(name)
                            + "); -fx-background-radius: " + (size / 2) + ";"
            );

            Label initials = new Label(getInitials(name));
            initials.getStyleClass().add("avatar-text");

            colorAvatar.getChildren().add(initials);

            avatar.getChildren().add(colorAvatar);
        }

        Circle onlineDot = new Circle(5);
        onlineDot.getStyleClass().add("online-dot");

        avatar.getChildren().add(onlineDot);
        StackPane.setAlignment(onlineDot, Pos.BOTTOM_RIGHT);

        return avatar;
    }

    private void updateRightPanelInfo() {
        int chatsCount = chatHistory.size();

        int unreadCount = 0;

        for (int count : unreadMessages.values()) {
            unreadCount += count;
        }

        if (chatsCountLabel != null) {
            chatsCountLabel.setText(String.valueOf(chatsCount));
        }

        if (unreadCountLabel != null) {
            unreadCountLabel.setText(String.valueOf(unreadCount));
        }
    }
}