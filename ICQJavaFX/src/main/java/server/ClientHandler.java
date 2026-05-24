package server;

import protocol.XMLProtocol;

import java.io.*;
import java.net.Socket;

public class ClientHandler extends Thread {

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;
    private String userName;
    private String avatarPath;

    public ClientHandler(Socket socket) {
        this.socket = socket;

        try {
            reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream())
            );

            writer = new PrintWriter(
                    socket.getOutputStream(),
                    true
            );

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public String getUserName() {
        return userName;
    }

    public String getAvatarPath() {
        return avatarPath;
    }

    public void sendMessage(String message) {
        writer.println(message);
    }

    @Override
    public void run() {
        try {
            userName = reader.readLine();
            avatarPath = reader.readLine();

            ServerCore.addLog(userName + " connected.");
            ServerCore.broadcastUserList();

            while (true) {
                String xml = reader.readLine();

                if (xml == null) {
                    break;
                }

                String type = XMLProtocol.getType(xml);
                String from = XMLProtocol.getFrom(xml);
                String to = XMLProtocol.getTo(xml);

                if (type.equals("private")) {
                    String text = XMLProtocol.getText(xml);

                    if (text.equalsIgnoreCase("exit")) {
                        ServerCore.addLog(from + " disconnected.");
                        break;
                    }

                    ServerCore.addLog(from + " -> " + to + ": " + text);
                    ServerCore.sendPrivateMessage(to, xml);
                    ServerCore.addSession(from, to);
                }

                if (type.equals("image")) {
                    String fileName = XMLProtocol.getFileName(xml);

                    ServerCore.addLog(from + " -> " + to + ": image " + fileName);
                    ServerCore.sendPrivateMessage(to, xml);
                    ServerCore.addSession(from, to);
                }

                if (type.equals("voice")) {
                    String fileName = XMLProtocol.getFileName(xml);

                    ServerCore.addLog(from + " -> " + to + ": voice " + fileName);
                    ServerCore.sendPrivateMessage(to, xml);
                    ServerCore.addSession(from, to);
                }
            }

        } catch (IOException e) {
            ServerCore.addLog(userName + " disconnected.");
        } finally {
            ServerCore.removeClient(this);

            try {
                socket.close();
            } catch (IOException e) {
                ServerCore.addLog("Error closing client socket.");
            }
        }
    }
}