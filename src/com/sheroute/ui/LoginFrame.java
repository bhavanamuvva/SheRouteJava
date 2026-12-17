package com.sheroute.ui;

import com.sheroute.dao.UserDao;
import com.sheroute.db.DatabaseConfig;
import com.sheroute.model.User;
import com.sheroute.service.AuthService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Java Swing Login & Registration Screen.
 */
public class LoginFrame extends JFrame {
    private final AuthService authService;

    private JTextField loginEmailField;
    private JPasswordField loginPasswordField;

    private JTextField regNameField;
    private JTextField regEmailField;
    private JTextField regPhoneField;
    private JPasswordField regPasswordField;
    private JPasswordField regConfirmField;

    private JLabel statusLabel;

    public LoginFrame() {
        this.authService = new AuthService(new UserDao());
        setTitle("SheRoute — Safety-Aware Route Finder (Login)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(520, 500);
        setLocationRelativeTo(null);
        setResizable(false);
        initComponents();
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.BG);
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 18, 24));

        // Header with SheRoute Logo
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBackground(Theme.PRIMARY);
        header.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));

        SheRouteLogoPanel logo = new SheRouteLogoPanel(true, true);
        logo.setAlignmentX(LEFT_ALIGNMENT);
        JLabel subtitle = Theme.createLabel("Java Swing • Core Java • JDBC • MySQL", Theme.SMALL_FONT, new Color(0xF3, 0xD9, 0xFA));
        subtitle.setAlignmentX(LEFT_ALIGNMENT);
        header.add(logo);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitle);
        root.add(header, BorderLayout.NORTH);

        // Tabs for Login & Register
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.BODY_FONT);
        tabs.addTab("Sign In", buildLoginPanel());
        tabs.addTab("Create Account", buildRegisterPanel());
        root.add(tabs, BorderLayout.CENTER);

        // Footer with DB status check
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        statusLabel = Theme.createLabel("Ready. Connect to MySQL (sheroute_db).", Theme.SMALL_FONT, Theme.TEXT_MUTED);
        JButton testDbBtn = Theme.createSecondaryButton("Test MySQL");
        testDbBtn.addActionListener(e -> {
            String result = DatabaseConfig.testConnection();
            boolean ok = result.startsWith("Connected");
            statusLabel.setText(result);
            statusLabel.setForeground(ok ? Theme.TEAL : Theme.DANGER);
        });
        footer.add(statusLabel, BorderLayout.CENTER);
        footer.add(testDbBtn, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private JPanel buildLoginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 6, 8, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        loginEmailField = new JTextField(22);
        loginPasswordField = new JPasswordField(22);

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.3;
        panel.add(Theme.createLabel("Email:", Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 1; gbc.weightx = 0.7;
        panel.add(loginEmailField, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.3;
        panel.add(Theme.createLabel("Password:", Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 1; gbc.weightx = 0.7;
        panel.add(loginPasswordField, gbc);

        JButton loginBtn = Theme.createPrimaryButton("Sign In to Dashboard");
        loginBtn.addActionListener(e -> handleLogin());

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnRow.setOpaque(false);
        btnRow.add(loginBtn);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        gbc.insets = new Insets(18, 6, 4, 6);
        panel.add(btnRow, gbc);

        getRootPane().setDefaultButton(loginBtn);
        return panel;
    }

    private JPanel buildRegisterPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(14, 24, 14, 24));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        regNameField = new JTextField(20);
        regEmailField = new JTextField(20);
        regPhoneField = new JTextField(20);
        regPasswordField = new JPasswordField(20);
        regConfirmField = new JPasswordField(20);

        addFormRow(panel, gbc, 0, "Full Name:", regNameField);
        addFormRow(panel, gbc, 1, "Email:", regEmailField);
        addFormRow(panel, gbc, 2, "Phone:", regPhoneField);
        addFormRow(panel, gbc, 3, "Password:", regPasswordField);
        addFormRow(panel, gbc, 4, "Confirm Password:", regConfirmField);

        JButton regBtn = Theme.createAccentButton("Register & Continue");
        regBtn.addActionListener(e -> handleRegister());

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnRow.setOpaque(false);
        btnRow.add(regBtn);

        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 2;
        gbc.insets = new Insets(12, 6, 4, 6);
        panel.add(btnRow, gbc);

        return panel;
    }

    private void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String labelText, JTextField field) {
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 1; gbc.weightx = 0.35;
        panel.add(Theme.createLabel(labelText, Theme.BODY_FONT, Theme.TEXT_DARK), gbc);
        gbc.gridx = 1; gbc.weightx = 0.65;
        field.setPreferredSize(new Dimension(200, 28));
        panel.add(field, gbc);
    }

    private void handleLogin() {
        try {
            User user = authService.login(
                    loginEmailField.getText(),
                    new String(loginPasswordField.getPassword())
            );
            openDashboard(user);
        } catch (AuthService.AuthException ex) {
            statusLabel.setText(ex.getMessage());
            statusLabel.setForeground(Theme.DANGER);
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Login Failed", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void handleRegister() {
        try {
            User user = authService.register(
                    regNameField.getText(),
                    regEmailField.getText(),
                    regPhoneField.getText(),
                    new String(regPasswordField.getPassword()),
                    new String(regConfirmField.getPassword())
            );
            JOptionPane.showMessageDialog(this, "Account created! Welcome, " + user.getFullName() + ".", "Registered", JOptionPane.INFORMATION_MESSAGE);
            openDashboard(user);
        } catch (AuthService.AuthException ex) {
            statusLabel.setText(ex.getMessage());
            statusLabel.setForeground(Theme.DANGER);
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Registration Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void openDashboard(User user) {
        MainDashboardFrame dashboard = new MainDashboardFrame(user);
        dashboard.setVisible(true);
        dispose();
    }
}
