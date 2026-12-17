package com.sheroute.ui;

import javax.swing.SwingUtilities;

/**
 * Application entry point for SheRoute Java Swing Desktop.
 */
public class Main {
    public static void main(String[] args) {
        Theme.applyLookAndFeel();
        SwingUtilities.invokeLater(() -> {
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
        });
    }
}
