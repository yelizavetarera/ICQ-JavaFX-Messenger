package server;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;

public class ServerCore {

    private static final int PORT = 5000;

    private static ArrayList<ClientHandler> clients = new ArrayList<>();

    private static ObservableList<String> logs =
            FXCollections.observableArrayList();

    private static ObservableList<String> sessions =
            FXCollections.observableArrayList();

    private static ObservableList<String> users =
            FXCollections.observableArrayList();

    public static ObservableList<String> getLogs() {
        return logs;
    }

    public static ObservableList<String> getSessions() {
        return sessions;
    }

    public static ObservableList<String> getUsers() {
        return users;
    }

    public static void startServer() {
        Thread serverThread = new Thread(() -> {
            try {
                ServerSocket serverSocket = new ServerSocket(PORT);

                addLog("Server started on port " + PORT);
                addLog("Waiting for clients...");

                while (true) {
                    Socket socket = serverSocket.accept();

                    addLog("New client connected.");

                    ClientHandler clientHandler =
                            new ClientHandler(socket);

                    clients.add(clientHandler);
                    clientHandler.start();
                }

            } catch (IOException e) {
                addLog("Server error: " + e.getMessage());
            }
        });

        serverThread.setDaemon(true);
        serverThread.start();
    }

    public static void sendPrivateMessage(String to, String message) {
        for (ClientHandler client : clients) {
            if (client.getUserName() != null &&
                    client.getUserName().equals(to)) {

                client.sendMessage(message);
                return;
            }
        }

        addLog("User not found: " + to);
    }

    public static void broadcastUserList() {
        StringBuilder usersText = new StringBuilder();

        Platform.runLater(() -> users.clear());

        for (ClientHandler client : clients) {
            if (client.getUserName() != null) {
                usersText
                        .append(client.getUserName())
                        .append("|")
                        .append(client.getAvatarPath() == null ? "NO_AVATAR" : client.getAvatarPath())
                        .append(",");

                Platform.runLater(() ->
                        users.add(client.getUserName())
                );
            }
        }

        String userListMessage =
                "<message>" +
                        "<type>userlist</type>" +
                        "<from>server</from>" +
                        "<to>all</to>" +
                        "<text>" + usersText + "</text>" +
                        "</message>";

        for (ClientHandler client : clients) {
            client.sendMessage(userListMessage);
        }
    }

    public static void removeClient(ClientHandler client) {
        clients.remove(client);
        broadcastUserList();
    }

    public static void addLog(String message) {
        Platform.runLater(() -> logs.add(message));
    }

    public static void addSession(String from, String to) {
        String session = from + " <--> " + to;

        Platform.runLater(() -> {
            if (!sessions.contains(session)) {
                sessions.add(session);
            }
        });
    }
}