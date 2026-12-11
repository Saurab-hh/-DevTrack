package com.devtrack.view.dialogs;

import com.devtrack.controller.IssueController;
import com.devtrack.controller.UserController;
import com.devtrack.model.Issue;
import com.devtrack.model.User;
import com.devtrack.view.theme.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Dialog for assigning or reassigning an issue to an active developer.
 */
public class AssignIssueDialog extends JDialog {

    private final IssueController issueController;
    private final UserController userController;
    private final Issue issue;
    private boolean saved;

    private final JComboBox<User> developerBox = new JComboBox<>();
    private final JTextField notesField = new JTextField(26);

    public AssignIssueDialog(
            Frame owner,
            IssueController issueController,
            UserController userController,
            Issue issue) {
        super(owner, "Assign Issue - " + issue.getIssueCode(), true);
        this.issueController = issueController;
        this.userController = userController;
        this.issue = issue;
        loadDevelopers();
        buildUi();
        pack();
        setLocationRelativeTo(owner);
    }

    private void loadDevelopers() {
        for (User dev : userController.getActiveDevelopers()) {
            developerBox.addItem(dev);
        }
    }

    private void buildUi() {
        setLayout(new BorderLayout(10, 10));
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 8, 18));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        form.add(new JLabel("Issue:"), gbc);
        gbc.gridx = 1;
        form.add(new JLabel(issue.getIssueCode() + " - " + issue.getTitle()), gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        form.add(new JLabel("Developer:"), gbc);
        gbc.gridx = 1;
        form.add(developerBox, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        form.add(new JLabel("Assignment Note:"), gbc);
        gbc.gridx = 1;
        form.add(notesField, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 12));
        JButton cancelBtn = ThemeManager.secondaryButton("Cancel");
        JButton assignBtn = ThemeManager.primaryButton("Assign Developer");
        cancelBtn.addActionListener(e -> dispose());
        assignBtn.addActionListener(e -> onAssign());
        actions.add(cancelBtn);
        actions.add(assignBtn);

        add(form, BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);
    }

    private void onAssign() {
        User dev = (User) developerBox.getSelectedItem();
        if (dev == null) {
            ThemeManager.showInfo(this, "No Developers", "No active developers found.");
            return;
        }
        try {
            issueController.assignIssue(issue.getId(), dev.getId(), notesField.getText());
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
