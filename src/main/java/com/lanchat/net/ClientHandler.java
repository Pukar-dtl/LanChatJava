package com.lanchat.net;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ClientHandler extends Thread {

    private final Socket socket;
    private final ChatServer server;
    private BufferedReader in;
    private PrintWriter out;
    private String username;

    public ClientHandler(Socket socket, ChatServer server) {
        this.socket = socket;
        this.server = server;
        setDaemon(true);
    }

    @Override
    public void run() {
        try {
            in  = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

            String line;
            while ((line = in.readLine()) != null) handle(line);
        } catch (IOException ignored) {
        } finally {
            if (username != null) server.unregister(username);
            try { socket.close(); } catch (IOException ignored) {}
        }
    }

    private void handle(String line) {
        String[] p = line.split("\\|", -1);
        switch (p[0]) {
            case "LOGIN" -> {
                String name = p[1].trim();
                if (name.isEmpty() || name.length() > 64) {
                    send("ERROR|Invalid name");
                    return;
                }
                if (server.register(name, this)) {
                    username = name;
                    send("OK|Welcome " + name);
                } else send("ERROR|Name already taken");
            }
            case "MSG" -> {
                if (username == null) return;
                String recipient = p[1];
                String text = p.length > 2 ? p[2] : "";
                if (!text.isBlank()) server.routeMessage(username, recipient, text);
            }
            case "HISTORY" -> {
                if (username == null) return;
                String peer = p.length > 1 ? p[1] : "ALL";
                server.sendHistory(username, peer, this);
            }
            case "DELETE" -> {
                if (username == null) return;
                try {
                    long id = Long.parseLong(p[1]);
                    server.deleteMessage(username, id);
                } catch (NumberFormatException ignored) {}
            }
            case "LOGOUT" -> {
                try { socket.close(); } catch (IOException ignored) {}
            }
        }
    }

    public synchronized void send(String line) {
        if (out != null) out.println(line);
    }
}