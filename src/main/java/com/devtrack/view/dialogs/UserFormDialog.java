package com.devtrack.view.dialogs;

import com.devtrack.controller.UserController;
import com.devtrack.model.User;
import com.devtrack.model.enums.Role;
import com.devtrack.view.theme.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Dialog for creating or editing a user account.
 */
public class UserFormDialog extends JDialog {

    private final UserController userController;
    private final User existingUser;
    private boolean saved;

    private final JTextField usernameField = new JTextField(22);
    private final JTextField fullNameField = new JTextField(22);
    private final JTextField emailField = new JTextField(22);
    private final JComboBox<Role> roleBox = new JComboBox<>(Role.values());
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JCheckBox activeCheck = new JCheckBox("Account Active", true);

    public UserFormDialog(Frame owner, UserController userController, User existingUser) {
        super(owner, existingUser == null ? "Add Team Member" : "Edit Team Member", true);
        this.userController = userController;
        this.existingUser = existingUser;
        buildUi();
        populateIfEditing();
        pack();
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        setLayout(new BorderLayout(10, 10));
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 8, 18));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addRow(form, gbc, 0, "Username:", usernameField);
        addRow(form, gbc, 1, "Full Name:", fullNameField);
        addRow(form, gbc, 2, "Email:", emailField);
        addRow(form, gbc, 3, "Role:", roleBox);
        if (existingUser == null) {
            addRow(form, gbc, 4, "Password (min 8 chars):", passwordField);
        } else {
            addRow(form, gbc, 4, "Status:", activeCheck);
        }

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 12));
        JButton cancelBtn = ThemeManager.secondaryButton("Cancel");
        JButton saveBtn = ThemeManager.primaryButton(existingUser == null ? "Create User" : "Save Changes");
        cancelBtn.addActionListener(e -> dispose());
        saveBtn.addActionListener(e -> onSave());
        actions.add(cancelBtn);
        actions.add(saveBtn);

        add(form, BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        panel.add(comp, gbc);
    }

    private void populateIfEditing() {
        if (existingUser == null) {
            return;
        }
        usernameField.setText(existingUser.getUsername());
        usernameField.setEnabled(false);
        fullNameField.setText(existingUser.getFullName());
        emailField.setText(existingUser.getEmail());
        roleBox.setSelectedItem(existingUser.getRole());
        activeCheck.setSelected(existingUser.isActive());
    }

    private void onSave() {
        try {
            if (existingUser == null) {
                userController.createUser(
                        usernameField.getText(),
                        emailField.getText(),
                        fullNameField.getText(),
                        new String(passwordField.getPassword()),
                        (Role) roleBox.getSelectedItem()
                );
            } else {
                userController.updateUser(
                        existingUser.getId(),
                        emailField.getText(),
                        fullNameField.getText(),
                        (Role) roleBox.getSelectedItem(),
                        activeCheck.isSelected()
                );
            }
            saved = true;
            dispose();
        } catch (Exception ex) {
            ThemeManager.showError(this, ex);
        }
    }

    public boolean isSaved() {
        return saved;
    }
}
