package com.devtrack.view.dialogs;

import com.devtrack.controller.ProjectController;
import com.devtrack.controller.UserController;
import com.devtrack.model.Project;
import com.devtrack.model.ProjectMember;
import com.devtrack.model.User;
import com.devtrack.model.enums.ProjectRole;
import com.devtrack.util.DateUtil;
import com.devtrack.view.theme.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.util.List;

/**
 * Dialog for viewing, adding, and removing project team members.
 */
public class ProjectMembersDialog extends JDialog {

    private final ProjectController projectController;
    private final UserController userController;
    private final Project project;
    private final boolean canManage;

    private final DefaultTableModel tableModel;
    private final JTable membersTable;
    private final JComboBox<User> userCombo = new JComboBox<>();
    private final JComboBox<ProjectRole> roleCombo = new JComboBox<>(ProjectRole.values());
    private List<ProjectMember> currentMembers = List.of();

    public ProjectMembersDialog(
            Frame owner,
            ProjectController projectController,
            UserController userController,
            Project project,
            boolean canManage) {
        super(owner, "Team Members - " + project.getProjectKey() + " (" + project.getName() + ")", true);
        this.projectController = projectController;
        this.userController = userController;
        this.project = project;
        this.canManage = canManage;

        this.tableModel = new DefaultTableModel(
                new Object[]{"User ID", "Full Name", "Username", "System Role", "Project Role", "Joined"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        this.membersTable = new JTable(tableModel);
        ThemeManager.styleTable(membersTable);

        buildUi();
        loadData();
        setPreferredSize(new Dimension(720, 440));
        pack();
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        setLayout(new BorderLayout(10, 10));
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        if (canManage) {
            JPanel addBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
            addBar.add(new JLabel("User:"));
            addBar.add(userCombo);
            addBar.add(new JLabel("Project Role:"));
            addBar.add(roleCombo);
            JButton addBtn = ThemeManager.primaryButton("Add Member");
            addBtn.addActionListener(e -> onAddMember());
            addBar.add(addBtn);
            root.add(addBar, BorderLayout.NORTH);
        }

        root.add(new JScrollPane(membersTable), BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        if (canManage) {
            JButton removeBtn = ThemeManager.dangerButton("Remove Selected");
            removeBtn.addActionListener(e -> onRemoveSelected());
            footer.add(removeBtn);
        }
        JButton closeBtn = ThemeManager.secondaryButton("Close");
        closeBtn.addActionListener(e -> dispose());
        footer.add(closeBtn);
        root.add(footer, BorderLayout.SOUTH);

        add(root, BorderLayout.CENTER);
    }

    private void loadData() {
        try {
            currentMembers = projectController.getMembers(project.getId());
            tableModel.setRowCount(0);
            for (ProjectMember m : currentMembers) {
                tableModel.addRow(new Object[]{
                        m.getUserId(),
                        m.getFullName(),
                        m.getUsername(),
                        m.getSystemRole().getDisplayName(),
                        m.getProjectRole().getDisplayName(),
                        DateUtil.formatDateTime(m.getJoinedAt())
                });
            }

            if (canManage) {
                userCombo.removeAllItems();
                for (User u : userController.getAllUsers()) {
                    if (u.isActive()) {
                        userCombo.addItem(u);
                    }
                }
            }
        } catch (Exception ex) {
            ThemeManager.showError(this, ex);
        }
    }

    private void onAddMember() {
        User selected = (User) userCombo.getSelectedItem();
        ProjectRole role = (ProjectRole) roleCombo.getSelectedItem();
        if (selected == null) {
            return;
        }
        try {
            projectController.addMember(project.getId(), selected.getId(), role);
            loadData();
        } catch (Exception ex) {
            ThemeManager.showError(this, ex);
        }
    }

    private void onRemoveSelected() {
        int viewRow = membersTable.getSelectedRow();
        if (viewRow < 0) {
            ThemeManager.showInfo(this, "No Selection", "Please select a member to remove.");
            return;
        }
        int modelRow = membersTable.convertRowIndexToModel(viewRow);
        ProjectMember member = currentMembers.get(modelRow);
        if (!ThemeManager.confirm(this, "Remove Member",
                "Remove " + member.getFullName() + " from " + project.getName() + "?")) {
            return;
        }
        try {
            projectController.removeMember(project.getId(), member.getUserId());
            loadData();
        } catch (Exception ex) {
            ThemeManager.showError(this, ex);
        }
    }
}
