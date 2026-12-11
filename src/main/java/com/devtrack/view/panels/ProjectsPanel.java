package com.devtrack.view.panels;

import com.devtrack.controller.ProjectController;
import com.devtrack.controller.UserController;
import com.devtrack.model.Project;
import com.devtrack.model.User;
import com.devtrack.model.enums.Role;
import com.devtrack.util.DateUtil;
import com.devtrack.view.dialogs.ProjectFormDialog;
import com.devtrack.view.dialogs.ProjectMembersDialog;
import com.devtrack.view.theme.AppColors;
import com.devtrack.view.theme.BadgeRenderer;
import com.devtrack.view.theme.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.util.List;

/**
 * Panel displaying software projects, progress bars, and team member controls.
 */
public class ProjectsPanel extends JPanel {

    private final ProjectController projectController;
    private final UserController userController;
    private final User currentUser;

    private final DefaultTableModel tableModel;
    private final JTable table;
    private List<Project> projects = List.of();

    public ProjectsPanel(ProjectController projectController, UserController userController, User currentUser) {
        this.projectController = projectController;
        this.userController = userController;
        this.currentUser = currentUser;

        this.tableModel = new DefaultTableModel(
                new Object[]{"Key", "Project Name", "Status", "Members", "Total Issues", "Resolved", "Progress", "Start Date", "Target End", "Lead"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        this.table = new JTable(tableModel);
        ThemeManager.styleTable(table);
        table.getColumnModel().getColumn(2).setCellRenderer(new BadgeRenderer());
        table.getColumnModel().getColumn(6).setCellRenderer(new ProgressRenderer());

        buildUi();
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 12));
        setBackground(AppColors.CANVAS_BG);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        boolean isAdmin = currentUser.getRole() == Role.ADMIN;

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);

        if (isAdmin) {
            JButton newBtn = ThemeManager.primaryButton("+ New Project");
            newBtn.addActionListener(e -> onCreate());
            toolbar.add(newBtn);

            JButton editBtn = ThemeManager.secondaryButton("Edit Project");
            editBtn.addActionListener(e -> onEdit());
            toolbar.add(editBtn);

            JButton deleteBtn = ThemeManager.dangerButton("Delete Project");
            deleteBtn.addActionListener(e -> onDelete());
            toolbar.add(deleteBtn);
        }

        JButton membersBtn = ThemeManager.secondaryButton(isAdmin ? "Manage Members" : "View Team Members");
        membersBtn.addActionListener(e -> onMembers(isAdmin));
        toolbar.add(membersBtn);

        JButton refreshBtn = ThemeManager.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refresh());
        toolbar.add(refreshBtn);

        add(toolbar, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    public void refresh() {
        try {
            projects = projectController.getVisibleProjects();
            tableModel.setRowCount(0);
            for (Project p : projects) {
                tableModel.addRow(new Object[]{
                        p.getProjectKey(),
                        p.getName(),
                        p.getStatus(),
                        p.getMemberCount(),
                        p.getTotalIssues(),
                        p.getResolvedIssues(),
                        p.getProgressPercent(),
                        DateUtil.formatDate(p.getStartDate()),
                        DateUtil.formatDate(p.getTargetEndDate()),
                        p.getCreatedByName()
                });
            }
        } catch (Exception ex) {
            ThemeManager.showError(this, ex);
        }
    }

    private Project getSelectedProject() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            ThemeManager.showInfo(this, "No Selection", "Please select a project from the table.");
            return null;
        }
        return projects.get(table.convertRowIndexToModel(viewRow));
    }

    private Frame getOwnerFrame() {
        return (Frame) SwingUtilities.getWindowAncestor(this);
    }

    private void onCreate() {
        ProjectFormDialog dialog = new ProjectFormDialog(getOwnerFrame(), projectController, null);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refresh();
        }
    }

    private void onEdit() {
        Project selected = getSelectedProject();
        if (selected == null) {
            return;
        }
        ProjectFormDialog dialog = new ProjectFormDialog(getOwnerFrame(), projectController, selected);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refresh();
        }
    }

    private void onMembers(boolean canManage) {
        Project selected = getSelectedProject();
        if (selected == null) {
            return;
        }
        ProjectMembersDialog dialog = new ProjectMembersDialog(
                getOwnerFrame(), projectController, userController, selected, canManage);
        dialog.setVisible(true);
        refresh();
    }

    private void onDelete() {
        Project selected = getSelectedProject();
        if (selected == null) {
            return;
        }
        if (!ThemeManager.confirm(this, "Delete Project",
                "Delete project '" + selected.getName() + "' (" + selected.getProjectKey()
                + ") and all its issues? This action cannot be undone.")) {
            return;
        }
        try {
            projectController.deleteProject(selected.getId());
            refresh();
        } catch (Exception ex) {
            ThemeManager.showError(this, ex);
        }
    }

    private static class ProgressRenderer extends JProgressBar implements TableCellRenderer {
        ProgressRenderer() {
            super(0, 100);
            setStringPainted(true);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            int pct = value instanceof Integer i ? i : 0;
            setValue(pct);
            setString(pct + "%");
            return this;
        }
    }
}
