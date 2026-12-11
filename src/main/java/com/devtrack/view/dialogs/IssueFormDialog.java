package com.devtrack.view.dialogs;

import com.devtrack.controller.IssueController;
import com.devtrack.controller.ProjectController;
import com.devtrack.controller.UserController;
import com.devtrack.model.Issue;
import com.devtrack.model.Project;
import com.devtrack.model.User;
import com.devtrack.model.enums.IssueType;
import com.devtrack.model.enums.Priority;
import com.devtrack.model.enums.Role;
import com.devtrack.model.enums.Severity;
import com.devtrack.util.DateUtil;
import com.devtrack.view.theme.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.List;

/**
 * Dialog for reporting a new issue or editing an existing issue's details.
 */
public class IssueFormDialog extends JDialog {

    private final IssueController issueController;
    private final ProjectController projectController;
    private final UserController userController;
    private final User currentUser;
    private final Issue existingIssue;
    private boolean saved;

    private final JComboBox<Project> projectBox = new JComboBox<>();
    private final JTextField titleField = new JTextField(30);
    private final JComboBox<IssueType> typeBox = new JComboBox<>(IssueType.values());
    private final JComboBox<Severity> severityBox = new JComboBox<>(Severity.values());
    private final JComboBox<Priority> priorityBox = new JComboBox<>(Priority.values());
    private final JComboBox<Object> assigneeBox = new JComboBox<>();
    private final JTextField dueDateField = new JTextField(14);
    private final JTextArea descriptionArea = new JTextArea(6, 30);

    public IssueFormDialog(
            Frame owner,
            IssueController issueController,
            ProjectController projectController,
            UserController userController,
            User currentUser,
            Issue existingIssue) {
        super(owner, existingIssue == null ? "Report New Issue" : "Edit Issue - " + existingIssue.getIssueCode(), true);
        this.issueController = issueController;
        this.projectController = projectController;
        this.userController = userController;
        this.currentUser = currentUser;
        this.existingIssue = existingIssue;
        loadReferenceData();
        buildUi();
        populateIfEditing();
        pack();
        setLocationRelativeTo(owner);
    }

    private void loadReferenceData() {
        List<Project> projects = projectController.getAllProjects();
        for (Project p : projects) {
            projectBox.addItem(p);
        }

        if (existingIssue == null && currentUser.getRole() == Role.ADMIN) {
            assigneeBox.addItem("Unassigned");
            for (User dev : userController.getActiveDevelopers()) {
                assigneeBox.addItem(dev);
            }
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

        int row = 0;
        addRow(form, gbc, row++, "Project:", projectBox);
        addRow(form, gbc, row++, "Title:", titleField);
        addRow(form, gbc, row++, "Type:", typeBox);
        addRow(form, gbc, row++, "Severity:", severityBox);
        addRow(form, gbc, row++, "Priority:", priorityBox);
        if (existingIssue == null && currentUser.getRole() == Role.ADMIN) {
            addRow(form, gbc, row++, "Assign Developer:", assigneeBox);
        }
        addRow(form, gbc, row++, "Due Date (yyyy-MM-dd):", dueDateField);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        form.add(new JLabel("Description:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        form.add(new JScrollPane(descriptionArea), gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 12));
        JButton cancelBtn = ThemeManager.secondaryButton("Cancel");
        JButton saveBtn = ThemeManager.primaryButton(existingIssue == null ? "Create Issue" : "Save Changes");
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
        if (existingIssue == null) {
            severityBox.setSelectedItem(Severity.MEDIUM);
            priorityBox.setSelectedItem(Priority.MEDIUM);
            return;
        }
        for (int i = 0; i < projectBox.getItemCount(); i++) {
            if (projectBox.getItemAt(i).getId() == existingIssue.getProjectId()) {
                projectBox.setSelectedIndex(i);
                break;
            }
        }
        projectBox.setEnabled(false);
        titleField.setText(existingIssue.getTitle());
        typeBox.setSelectedItem(existingIssue.getIssueType());
        severityBox.setSelectedItem(existingIssue.getSeverity());
        priorityBox.setSelectedItem(existingIssue.getPriority());
        if (existingIssue.getDueDate() != null) {
            dueDateField.setText(DateUtil.formatDate(existingIssue.getDueDate()));
        }
        descriptionArea.setText(existingIssue.getDescription());
    }

    private void onSave() {
        try {
            Project project = (Project) projectBox.getSelectedItem();
            if (project == null) {
                ThemeManager.showInfo(this, "No Project", "Please create a project before reporting an issue.");
                return;
            }
            LocalDate dueDate = DateUtil.parseOptionalDate(dueDateField.getText(), "Due date");
            IssueType type = (IssueType) typeBox.getSelectedItem();
            Severity severity = (Severity) severityBox.getSelectedItem();
            Priority priority = (Priority) priorityBox.getSelectedItem();

            if (existingIssue == null) {
                Long assigneeId = null;
                if (currentUser.getRole() == Role.ADMIN && assigneeBox.getSelectedItem() instanceof User u) {
                    assigneeId = u.getId();
                }
                issueController.createIssue(
                        project.getId(),
                        titleField.getText(),
                        descriptionArea.getText(),
                        type,
                        severity,
                        priority,
                        assigneeId,
                        dueDate
                );
            } else {
                issueController.updateIssue(
                        existingIssue.getId(),
                        titleField.getText(),
                        descriptionArea.getText(),
                        type,
                        severity,
                        priority,
                        dueDate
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
