package com.lanchat.ui;

import javax.swing.*;
import java.awt.*;

public class LoginDialog extends JDialog {

    public enum Role { HOST, CLIENT }

    private final JRadioButton hostBtn   = new JRadioButton("Host (this machine runs the chat server & owns the database)", true);
    private final JRadioButton clientBtn = new JRadioButton("Client (connect to an existing host)", false);
    private final ButtonGroup roleGroup  = new ButtonGroup();

    private final JTextField userField     = new JTextField(System.getProperty("user.name"), 14);
    private final JTextField serverField   = new JTextField("127.0.0.1", 14);
    private final JTextField portField     = new JTextField("5050", 6);

    private final JTextField    dbHostField = new JTextField("127.0.0.1", 14);
    private final JTextField    dbPortField = new JTextField("3306", 6);
    private final JTextField    dbNameField = new JTextField("lanchat", 10);
    private final JTextField    dbUserField = new JTextField("chatuser", 14);
    private final JPasswordField dbPassField = new JPasswordField(14);

    private final JPanel dbSection;

    private boolean confirmed;

    public LoginDialog(Frame owner) {
        super(owner, "LAN Chat — Connect", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        Theme.apply();
        getContentPane().setBackground(UIManager.getColor("Panel.background"));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        form.setBackground(UIManager.getColor("Panel.background"));

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        int y = 0;

        // Role selector
        hostBtn.setBackground(form.getBackground());
        clientBtn.setBackground(form.getBackground());
        roleGroup.add(hostBtn);
        roleGroup.add(clientBtn);

        JPanel rolePanel = new JPanel(new GridLayout(2, 1));
        rolePanel.setBackground(form.getBackground());
        rolePanel.setBorder(BorderFactory.createTitledBorder("Mode"));
        rolePanel.add(hostBtn);
        rolePanel.add(clientBtn);
        g.gridx = 0; g.gridy = y++; g.gridwidth = 2;
        form.add(rolePanel, g);

        // Identity
        g.gridwidth = 1;
        addRow(form, g, y++, "Display name:", userField);

        form.add(sectionLabel("Chat Server / LAN"), g(0, y++, 2));
        addRow(form, g, y++, "Chat server host:", serverField);
        addRow(form, g, y++, "Chat server port:", portField);

        // DB section (hidden for clients)
        dbSection = new JPanel(new GridBagLayout());
        dbSection.setBackground(form.getBackground());
        GridBagConstraints dg = new GridBagConstraints();
        dg.insets = new Insets(3, 3, 3, 3);
        dg.anchor = GridBagConstraints.WEST;
        dg.fill = GridBagConstraints.HORIZONTAL;

        int dy = 0;
        dbSection.add(sectionLabel("MariaDB (host only)"), g(0, dy++, 2));
        addRow(dbSection, dg, dy++, "DB host:", dbHostField);
        addRow(dbSection, dg, dy++, "DB port:", dbPortField);
        addRow(dbSection, dg, dy++, "Database:", dbNameField);
        addRow(dbSection, dg, dy++, "DB user:", dbUserField);
        addRow(dbSection, dg, dy++, "DB password:", dbPassField);

        g.gridx = 0; g.gridy = y++; g.gridwidth = 2;
        form.add(dbSection, g);

        // Buttons
        JButton connect = new JButton("Connect");
        JButton cancel  = new JButton("Cancel");
        connect.addActionListener(e -> { confirmed = true;  dispose(); });
        cancel .addActionListener(e -> { confirmed = false; dispose(); });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.setBackground(form.getBackground());
        buttons.add(cancel);
        buttons.add(connect);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(connect);

        hostBtn.addActionListener(e -> setClientMode(false));
        clientBtn.addActionListener(e -> setClientMode(true));

        setClientMode(false);
        pack();
        setLocationRelativeTo(owner);
    }

    private void setClientMode(boolean client) {
        dbSection.setVisible(!client);
        dbSection.setEnabled(!client);
        for (Component c : dbSection.getComponents()) c.setEnabled(!client);
        dbPassField.setEnabled(!client);
        pack();
    }

    private JLabel sectionLabel(String s) {
        JLabel l = new JLabel(s);
        l.setFont(l.getFont().deriveFont(Font.BOLD));
        l.setForeground(new Color(0x2A5DB0));
        return l;
    }

    private GridBagConstraints g(int x, int y, int w) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x; c.gridy = y; c.gridwidth = w;
        c.insets = new Insets(6, 4, 2, 4);
        c.anchor = GridBagConstraints.WEST;
        return c;
    }

    private void addRow(JPanel p, GridBagConstraints g, int y, String label, JComponent field) {
        g.gridx = 0; g.gridy = y; g.gridwidth = 1;
        g.anchor = GridBagConstraints.WEST;
        p.add(new JLabel(label), g);
        g.gridx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        p.add(field, g);
        g.fill = GridBagConstraints.NONE;
        g.weightx = 0;
    }

    public boolean isConfirmed()  { return confirmed; }
    public Role getRole()         { return hostBtn.isSelected() ? Role.HOST : Role.CLIENT; }
    public String getUsername()   { return userField.getText().trim(); }
    public String getServerHost() { return serverField.getText().trim(); }
    public int getServerPort()    { return Integer.parseInt(portField.getText().trim()); }
    public String getDbHost()     { return dbHostField.getText().trim(); }
    public int getDbPort()        { return Integer.parseInt(dbPortField.getText().trim()); }
    public String getDbName()     { return dbNameField.getText().trim(); }
    public String getDbUser()     { return dbUserField.getText().trim(); }
    public String getDbPass()     { return new String(dbPassField.getPassword()); }
}