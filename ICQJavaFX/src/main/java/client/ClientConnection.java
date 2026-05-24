package client;

import javafx.application.Platform;
import protocol.XMLProtocol;

import java.io.*;
import java.net.Socket;

public class ClientConnection {

    private static final String SERVER_IP = "127.0.0.1";
    private static final int SERVER_PORT = 5000;

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;

    private String userName;
    private String avatarPath;
    private ClientFXApp app;

    public ClientConnection(String userName, String avatarPath, ClientFXApp app) {
        this.userName = userName;
        this.avatarPath = avatarPath;
        this.app = app;
    }

    public void connect() throws IOException {
        socket = new Socket(SERVER_IP, SERVER_PORT);

        reader = new BufferedReader(
                new InputStreamReader(socket.getInputStream())
        );

        writer = new PrintWriter(
                socket.getOutputStream(),
                true
        );

        writer.println(userName);
        writer.println(avatarPath == null ? "NO_AVATAR" : avatarPath);

        startReceivingMessages();
    }

    private void startReceivingMessages() {
        Thread thread = new Thread(() -> {
            try {
                while (true) {
                    String message = reader.readLine();

                    if (message == null) {
                        break;
                    }

                    if (message.contains("<type>userlist</type>")) {
                        String users = XMLProtocol.getText(message);

                        Platform.runLater(() ->
                                app.updateUserList(users)
                        );
                    } else {
                        Platform.runLater(() ->
                                app.addReceivedMessage(message)
                        );
                    }
                }

            } catch (IOException e) {
                Platform.runLater(() ->
                        app.addSystemMessage("Disconnected from server.")
                );
            }
        });

        thread.setDaemon(true);
        thread.start();
    }

    public void sendPrivateMessage(String to, String text) {
        String xml = XMLProtocol.createMessage(
                "private",
                userName,
                to,
                text
        );

        writer.println(xml);
    }

    public void disconnect() {
        try {
            if (writer != null) {
                String xml = XMLProtocol.createMessage(
                        "private",
                        userName,
                        "server",
                        "exit"
                );
                writer.println(xml);
            }

            if (socket != null) {
                socket.close();
            }

        } catch (IOException e) {
            Platform.runLater(() ->
                    app.addSystemMessage("Error while disconnecting.")
            );
        }
    }

    public void sendImageMessage(String to, String fileName, String base64Data) {
        String xml = XMLProtocol.createMediaMessage(
                "image",
                userName,
                to,
                fileName,
                base64Data
        );

        writer.println(xml);
    }

    public void sendVoiceMessage(String to, String fileName, String base64Data) {
        String xml = XMLProtocol.createMediaMessage(
                "voice",
                userName,
                to,
                fileName,
                base64Data
        );

        writer.println(xml);
    }
}