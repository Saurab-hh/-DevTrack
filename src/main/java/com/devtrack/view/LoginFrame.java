package com.devtrack.view;

import com.devtrack.config.AppContext;
import com.devtrack.controller.AuthController;
import com.devtrack.model.User;
import com.devtrack.view.theme.AppColors;
import com.devtrack.view.theme.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

/**
 * Modern sign-in window with first-time administrator setup when no users exist yet.
 */
public class LoginFrame extends JFrame {

    private final AppContext appContext;
    private final AuthController authController;

    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);

    public LoginFrame(AppContext appContext) {
        this.appContext = appContext;
        this.authController = appContext.getAuthController();

        setTitle("DevTrack - Sign In");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(780, 480));
        buildUi();
        pack();
        setLocationRelativeTo(null);
    }

    private void buildUi() {
        JPanel root = new JPanel(new GridLayout(1, 2));

        // Left brand panel
        JPanel brandPanel = new JPanel();
        brandPanel.setBackground(AppColors.SIDEBAR_BG);
        brandPanel.setLayout(new BoxLayout(brandPanel, BoxLayout.Y_AXIS));
        brandPanel.setBorder(BorderFactory.createEmptyBorder(60, 42, 60, 42));

        JLabel logoLabel = new JLabel("DevTrack");
        logoLabel.setFont(new Font("Segoe UI", Font.BOLD, 32));
        logoLabel.setForeground(Color.WHITE);

        JLabel taglineLabel = new JLabel("<html><body style='width:240px;'>"
                + "Developer Bug & Issue Tracking Platform.<br><br>"
                + "Track bugs, manage sprint priorities, enforce role workflows, and analyze team velocity."
                + "</body></html>");
        taglineLabel.setFont(ThemeManager.BODY_FONT);
        taglineLabel.setForeground(AppColors.SIDEBAR_TEXT);

        brandPanel.add(logoLabel);
        brandPanel.add(Box.createVerticalStrut(18));
        brandPanel.add(taglineLabel);
        brandPanel.add(Box.createVerticalGlue());

        // Right login form card
        JPanel rightWrapper = new JPanel(new GridBagLayout());
        rightWrapper.setBackground(AppColors.CANVAS_BG);

        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(AppColors.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.BORDER),
                BorderFactory.createEmptyBorder(28, 30, 28, 30)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;

        JLabel heading = new JLabel("Sign in to your account");
        heading.setFont(ThemeManager.TITLE_FONT);
        heading.setForeground(AppColors.TEXT_PRIMARY);
        gbc.gridy = 0;
        card.add(heading, gbc);

        gbc.gridy = 1;
        card.add(new JLabel("Username"), gbc);
        gbc.gridy = 2;
        card.add(usernameField, gbc);

        gbc.gridy = 3;
        card.add(new JLabel("Password"), gbc);
        gbc.gridy = 4;
        card.add(passwordField, gbc);

        JButton loginBtn = ThemeManager.primaryButton("Sign In");
        loginBtn.addActionListener(e -> onLogin());
        getRootPane().setDefaultButton(loginBtn);
        gbc.gridy = 5;
        gbc.insets = new Insets(14, 4, 6, 4);
        card.add(loginBtn, gbc);

        if (!safeHasAnyUsers()) {
            JButton setupBtn = ThemeManager.secondaryButton("First-Time Setup: Create Admin");
            setupBtn.addActionListener(e -> onBootstrapAdmin());
            gbc.gridy = 6;
            gbc.insets = new Insets(6, 4, 4, 4);
            card.add(setupBtn, gbc);
        }

        rightWrapper.add(card);
        root.add(brandPanel);
        root.add(rightWrapper);
        setContentPane(root);
    }

    private boolean safeHasAnyUsers() {
        try {
            return authController.hasAnyUsers();
        } catch (Exception ex) {
            ThemeManager.showError(this, ex);
            return true;
        }
    }

    private void onLogin() {
        try {
            User user = authController.login(
                    usernameField.getText(),
                    new String(passwordField.getPassword())
            );
            dispose();
            MainFrame mainFrame = new MainFrame(appContext, user);
            mainFrame.setVisible(true);
        } catch (Exception ex) {
            ThemeManager.showError(this, ex);
        }
    }

    private void onBootstrapAdmin() {
        JTextField userF = new JTextField(18);
        JTextField nameF = new JTextField(18);
        JTextField emailF = new JTextField(18);
        JPasswordField passF = new JPasswordField(18);

        JPanel panel = new JPanel(new GridLayout(4, 2, 8, 8));
        panel.add(new JLabel("Admin Username:"));
        panel.add(userF);
        panel.add(new JLabel("Full Name:"));
        panel.add(nameF);
        panel.add(new JLabel("Email:"));
        panel.add(emailF);
        panel.add(new JLabel("Password (min 8 chars):"));
        panel.add(passF);

        int res = JOptionPane.showConfirmDialog(
                this, panel, "Create Initial Administrator", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            authController.createInitialAdmin(
                    userF.getText(),
                    emailF.getText(),
                    nameF.getText(),
                    new String(passF.getPassword())
            );
            ThemeManager.showInfo(this, "Admin Created",
                    "Administrator account created. You can now sign in.");
            usernameField.setText(userF.getText().trim());
            passwordField.setText("");
        } catch (Exception ex) {
            ThemeManager.showError(this, ex);
        }
    }
}
