package com.devtrack.view.dialogs;

import com.devtrack.controller.ProjectController;
import com.devtrack.model.Project;
import com.devtrack.model.enums.ProjectStatus;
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

/**
 * Dialog for creating or editing a project.
 */
public class ProjectFormDialog extends JDialog {

    private final ProjectController projectController;
    private final Project existingProject;
    private boolean saved;

    private final JTextField keyField = new JTextField(16);
    private final JTextField nameField = new JTextField(28);
    private final JComboBox<ProjectStatus> statusBox = new JComboBox<>(ProjectStatus.values());
    private final JTextField startDateField = new JTextField(12);
    private final JTextField targetEndDateField = new JTextField(12);
    private final JTextArea descriptionArea = new JTextArea(4, 28);

    public ProjectFormDialog(Frame owner, ProjectController projectController, Project existingProject) {
        super(owner, existingProject == null ? "Create Project" : "Edit Project", true);
        this.projectController = projectController;
        this.existingProject = existingProject;
        buildUi();
        populateIfEditing();
        pack();
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        setLayout(new BorderLayout(12, 12));
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 8, 18));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addRow(form, gbc, 0, "Project Key (e.g. DEV):", keyField);
        addRow(form, gbc, 1, "Project Name:", nameField);
        addRow(form, gbc, 2, "Status:", statusBox);
        addRow(form, gbc, 3, "Start Date (yyyy-MM-dd):", startDateField);
        addRow(form, gbc, 4, "Target End Date (optional):", targetEndDateField);

        gbc.gridx = 0;
        gbc.gridy = 5;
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
        JButton saveBtn = ThemeManager.primaryButton(existingProject == null ? "Create Project" : "Save Changes");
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
        if (existingProject == null) {
            startDateField.setText(LocalDate.now().toString());
            statusBox.setSelectedItem(ProjectStatus.ACTIVE);
            return;
        }
        keyField.setText(existingProject.getProjectKey());
        nameField.setText(existingProject.getName());
        statusBox.setSelectedItem(existingProject.getStatus());
        startDateField.setText(DateUtil.formatDate(existingProject.getStartDate()));
        if (existingProject.getTargetEndDate() != null) {
            targetEndDateField.setText(DateUtil.formatDate(existingProject.getTargetEndDate()));
        }
        descriptionArea.setText(existingProject.getDescription() != null ? existingProject.getDescription() : "");
    }

    private void onSave() {
        try {
            LocalDate start = DateUtil.parseOptionalDate(startDateField.getText(), "Start date");
            LocalDate end = DateUtil.parseOptionalDate(targetEndDateField.getText(), "Target end date");
            ProjectStatus status = (ProjectStatus) statusBox.getSelectedItem();

            if (existingProject == null) {
                projectController.createProject(
                        keyField.getText(),
                        nameField.getText(),
                        descriptionArea.getText(),
                        status,
                        start,
                        end
                );
            } else {
                projectController.updateProject(
                        existingProject.getId(),
                        keyField.getText(),
                        nameField.getText(),
                        descriptionArea.getText(),
                        status,
                        start,
                        end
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
