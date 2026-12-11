package com.devtrack;

import com.devtrack.config.AppContext;
import com.devtrack.config.ConnectionManager;
import com.devtrack.view.LoginFrame;
import com.devtrack.view.theme.ThemeManager;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Application entry point for DevTrack.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        ThemeManager.install();

        SwingUtilities.invokeLater(() -> {
            try {
                ConnectionManager connectionManager = ConnectionManager.fromDefaultConfig();
                connectionManager.verifyConnectivity();
                AppContext context = new AppContext(connectionManager);
                new LoginFrame(context).setVisible(true);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(
                        null,
                        "Unable to start DevTrack:\n\n" + ex.getMessage(),
                        "Database Connection Error",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        });
    }
}
