package com.lanchat.ui;

import com.lanchat.net.ChatServer;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatFrame extends JFrame {

    private final String username;
    private final String serverHost;
    private final int serverPort;

    private final DefaultListModel<String> usersModel = new DefaultListModel<>();
    private final JList<String> usersList = new JList<>(usersModel);
    private final JTextPane chatPane = new JTextPane();
    private final JTextField inputField = new JTextField();
    private final JLabel statusLabel = new JLabel("Connecting…");
    private final JToggleButton darkToggle = new JToggleButton("🌙");
    private final StyledDocument doc = chatPane.getStyledDocument();

    /** message-id per rendered block of text (start offset -> id) */
    private final List<Long> lineIds = new ArrayList<>();
    private final List<Integer> lineStarts = new ArrayList<>();

    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private volatile boolean connected;
    private final ExecutorService io = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "chat-io"); t.setDaemon(true); return t;
    });

    private String currentPeer = "ALL";

    public ChatFrame(String username, String serverHost, int serverPort, ChatServer server) {
        super("LAN Chat — " + username);
        this.username = username;
        this.serverHost = serverHost;
        this.serverPort = serverPort;

        buildUi();
        applyThemeColors();
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { shutdown(); }
        });

        setSize(900, 620);
        setLocationRelativeTo(null);

        connect();
        if (server != null) statusLabel.setText("Hosting on " + serverPort + " — connected as " + username);
    }

    private void buildUi() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        header.setBackground(Theme.headerBg());
        header.setName("header");

        JLabel title = new JLabel("LAN Chat");
        title.setForeground(Color.WHITE);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        statusLabel.setForeground(new Color(0xDDEEFF));

        darkToggle.setToolTipText("Toggle dark mode");
        darkToggle.addActionListener(e -> {
            Theme.dark = darkToggle.isSelected();
            Theme.apply();
            applyThemeColors();
        });

        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        headerRight.setOpaque(false);
        headerRight.add(statusLabel);
        headerRight.add(darkToggle);

        header.add(title, BorderLayout.WEST);
        header.add(headerRight, BorderLayout.EAST);

        usersList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        usersList.setCellRenderer(new UserCellRenderer());
        JScrollPane usersScroll = new JScrollPane(usersList);
        usersScroll.setPreferredSize(new Dimension(210, 0));
        usersScroll.setBorder(BorderFactory.createTitledBorder("Online"));
        usersList.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            String sel = usersList.getSelectedValue();
            if (sel != null && !sel.equals(username)) {
                currentPeer = sel.equals("ALL") ? "ALL" : sel;
                reloadHistory();
            }
        });

        chatPane.setEditable(false);
        chatPane.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        chatPane.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e)  { maybeShowContext(e); }
            @Override public void mouseReleased(MouseEvent e) { maybeShowContext(e); }
        });
        JScrollPane chatScroll = new JScrollPane(chatPane);

        inputField.setFont(inputField.getFont().deriveFont(14f));
        JButton send = new JButton("Send");
        JPanel inputPanel = new JPanel(new BorderLayout(6, 0));
        inputPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(send, BorderLayout.EAST);

        ActionListener sendAction = e -> sendCurrent();
        send.addActionListener(sendAction);
        inputField.addActionListener(sendAction);

        JPanel center = new JPanel(new BorderLayout());
        center.add(chatScroll, BorderLayout.CENTER);
        center.add(inputPanel, BorderLayout.SOUTH);

        JPanel main = new JPanel(new BorderLayout());
        main.add(usersScroll, BorderLayout.WEST);
        main.add(center, BorderLayout.CENTER);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(header, BorderLayout.NORTH);
        getContentPane().add(main, BorderLayout.CENTER);

        usersModel.addElement("ALL");
    }

    private void applyThemeColors() {
        getContentPane().setBackground(UIManager.getColor("Panel.background"));
        chatPane.setBackground(Theme.bodyBg());
        chatPane.setForeground(Theme.bodyFg());
        inputField.setBackground(UIManager.getColor("TextField.background"));
        inputField.setForeground(UIManager.getColor("TextField.foreground"));
        usersList.setBackground(UIManager.getColor("List.background"));
        usersList.setForeground(UIManager.getColor("List.foreground"));
        repaint();
        reloadHistory(); 
    }

    private void maybeShowContext(MouseEvent e) {
        if (!e.isPopupTrigger()) return;
        int pos = chatPane.viewToModel2D(e.getPoint());
        Long id = findMessageIdAt(pos);
        if (id == null) return;

        JPopupMenu menu = new JPopupMenu();
        JMenuItem del = new JMenuItem("Delete this message");
        del.addActionListener(a -> {
            out.println("DELETE|" + id);
            lineIds.remove(id);          // optimistic; server will confirm via DEL
            reloadHistory();
        });
        menu.add(del);
        menu.show(chatPane, e.getX(), e.getY());
    }

    private Long findMessageIdAt(int charPos) {
        int idx = -1;
        for (int i = 0; i < lineStarts.size(); i++) {
            if (lineStarts.get(i) <= charPos) idx = i; else break;
        }
        if (idx < 0 || idx >= lineIds.size()) return null;
        return lineIds.get(idx);
    }

    //netwirking

    private void connect() {
        io.submit(() -> {
            try {
                socket = new Socket(serverHost, serverPort);
                in  = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
                connected = true;
                out.println("LOGIN|" + username);
                SwingUtilities.invokeLater(() -> statusLabel.setText("Connected as " + username));

                String line;
                while ((line = in.readLine()) != null) {
                    String finalLine = line;
                    SwingUtilities.invokeLater(() -> handleServerLine(finalLine));
                }
            } catch (IOException ex) {
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("Disconnected");
                    appendSystem("Connection error: " + ex.getMessage());
                });
            } finally {
                connected = false;
            }
        });

        SwingUtilities.invokeLater(() -> {
            // load history 
            Timer t = new Timer(400, ev -> {
                reloadHistory();
                ((Timer) ev.getSource()).stop();
            });
            t.setRepeats(false);
            t.start();
        });
    }

    private void handleServerLine(String line) {
        String[] p = line.split("\\|", -1);
        switch (p[0]) {
            case "OK"    -> appendSystem(p.length > 1 ? p[1] : "OK");
            case "ERROR" -> JOptionPane.showMessageDialog(this, p.length > 1 ? p[1] : "Server error",
                    "Error", JOptionPane.ERROR_MESSAGE);
            case "USERS" -> {
                String[] names = p.length > 1 && !p[1].isEmpty() ? p[1].split(",") : new String[0];
                usersModel.clear();
                usersModel.addElement("ALL");
                for (String n : names) if (!n.equals(username)) usersModel.addElement(n);
            }
            case "JOIN"  -> appendSystem(p[1] + " joined");
            case "LEAVE" -> appendSystem(p[1] + " left");
            case "SYS"   -> appendSystem(p[1]);
            case "MSG"   -> {
                long id = Long.parseLong(p[3]);
                appendMessage(id, p[1], p[2], p[5], p[4]);
            }
            case "HIST"  -> {
                long id = Long.parseLong(p[1]);
                String sender = p[2], recipient = p[3], ts = p[4];
                boolean deleted = "1".equals(p[5]);
                String text = p.length > 6 ? p[6] : "";
                appendHistoryRow(id, sender, recipient, text, ts, deleted);
            }
            case "HISTEND" -> { /* nothing */ }
            case "DEL" -> {
                long id = Long.parseLong(p[1]);
                reloadHistory();
            }
        }
    }

    private void sendCurrent() {
        String text = inputField.getText().trim();
        if (text.isEmpty() || !connected) return;
        out.println("MSG|" + currentPeer + "|" + text);
        inputField.setText("");
    }

    private void reloadHistory() {
        lineIds.clear();
        lineStarts.clear();
        chatPane.setText("");
        appendSystem("── history with " + ("ALL".equals(currentPeer) ? "everyone" : currentPeer) + " ──");
        if (connected && out != null) out.println("HISTORY|" + currentPeer);
    }

    // render

    private void appendMessage(long id, String sender, String recipient, String text, String ts) {
        renderRow(id, sender, recipient, text, ts, false);
    }

    private void appendHistoryRow(long id, String sender, String recipient, String text, String ts, boolean deleted) {
        renderRow(id, sender, recipient, text, ts, deleted);
    }

    private void renderRow(long id, String sender, String recipient, String text, String ts, boolean deleted) {
        boolean mine = sender.equals(username);
        boolean isBroadcast = "ALL".equals(recipient);

        try {
            int start = doc.getLength();
            lineIds.add(id);
            lineStarts.add(start);

            SimpleAttributeSet meta = new SimpleAttributeSet();
            StyleConstants.setForeground(meta, Theme.metaFg());
            StyleConstants.setFontSize(meta, 11);
            StyleConstants.setItalic(meta, true);
            String head = (isBroadcast && !mine ? "[" + sender + " → all]" : "[" + ts + "] " + (mine ? "me" : sender));
            doc.insertString(doc.getLength(), head + " ", meta);

            SimpleAttributeSet body = new SimpleAttributeSet();
            StyleConstants.setForeground(body, mine ? Theme.msgMine() : Theme.msgOther());
            StyleConstants.setFontSize(body, 13);
            if (deleted) {
                SimpleAttributeSet gone = new SimpleAttributeSet();
                StyleConstants.setForeground(gone, Theme.metaFg());
                StyleConstants.setItalic(gone, true);
                doc.insertString(doc.getLength(), "(message deleted)", gone);
            } else if (text.contains("**")) {
                String[] parts = text.split("\\*\\*");
                for (int i = 0; i < parts.length; i++) {
                    StyleConstants.setBold(body, i % 2 == 1);
                    doc.insertString(doc.getLength(), parts[i], body);
                }
                StyleConstants.setBold(body, false);
            } else {
                doc.insertString(doc.getLength(), text, body);
            }
            doc.insertString(doc.getLength(), "\n", null);
            chatPane.setCaretPosition(doc.getLength());
        } catch (BadLocationException ignored) {}
    }

    private void appendSystem(String text) {
        try {
            SimpleAttributeSet s = new SimpleAttributeSet();
            StyleConstants.setForeground(s, Theme.sysFg());
            StyleConstants.setItalic(s, true);
            StyleConstants.setFontSize(s, 11);
            doc.insertString(doc.getLength(), text + "\n", s);
            chatPane.setCaretPosition(doc.getLength());
        } catch (BadLocationException ignored) {}
    }

    private void shutdown() {
        try {
            if (out != null) out.println("LOGOUT");
            if (socket != null) socket.close();
        } catch (IOException ignored) {}
        io.shutdownNow();
        dispose();
    }

    private static class UserCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            String name = String.valueOf(value);
            if ("ALL".equals(name)) {
                l.setText("🌐  Everyone");
                l.setFont(l.getFont().deriveFont(Font.BOLD));
            } else {
                l.setText("👤  " + name);
            }
            l.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
            return l;
        }
    }
}