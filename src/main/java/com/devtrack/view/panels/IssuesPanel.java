package com.devtrack.view.panels;

import com.devtrack.controller.IssueController;
import com.devtrack.controller.ProjectController;
import com.devtrack.controller.UserController;
import com.devtrack.model.Issue;
import com.devtrack.model.Project;
import com.devtrack.model.User;
import com.devtrack.model.dto.IssueFilter;
import com.devtrack.model.dto.PriorityEvaluation;
import com.devtrack.model.enums.IssueStatus;
import com.devtrack.model.enums.Priority;
import com.devtrack.model.enums.Role;
import com.devtrack.model.enums.Severity;
import com.devtrack.util.DateUtil;
import com.devtrack.view.dialogs.AssignIssueDialog;
import com.devtrack.view.dialogs.IssueDetailDialog;
import com.devtrack.view.dialogs.IssueFormDialog;
import com.devtrack.view.theme.AppColors;
import com.devtrack.view.theme.BadgeRenderer;
import com.devtrack.view.theme.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Searchable, filterable issue tracker panel with rule-based attention column and role-gated actions.
 */
public class IssuesPanel extends JPanel {

    private final IssueController issueController;
    private final ProjectController projectController;
    private final UserController userController;
    private final User currentUser;

    private final JTextField searchField = new JTextField(16);
    private final JComboBox<Object> projectFilter = new JComboBox<>();
    private final JComboBox<Object> statusFilter = new JComboBox<>();
    private final JComboBox<Object> severityFilter = new JComboBox<>();
    private final JComboBox<Object> priorityFilter = new JComboBox<>();
    private final JComboBox<Object> assigneeFilter = new JComboBox<>();

    private final DefaultTableModel tableModel;
    private final JTable table;
    private List<Issue> currentIssues = List.of();

    public IssuesPanel(
            IssueController issueController,
            ProjectController projectController,
            UserController userController,
            User currentUser) {
        this.issueController = issueController;
        this.projectController = projectController;
        this.userController = userController;
        this.currentUser = currentUser;

        this.tableModel = new DefaultTableModel(
                new Object[]{"Code", "Title", "Project", "Type", "Severity", "Priority", "Attention", "Status", "Assignee", "Due Date"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        this.table = new JTable(tableModel);
        ThemeManager.styleTable(table);
        table.getColumnModel().getColumn(4).setCellRenderer(new BadgeRenderer());
        table.getColumnModel().getColumn(5).setCellRenderer(new BadgeRenderer());
        table.getColumnModel().getColumn(6).setCellRenderer(new BadgeRenderer());
        table.getColumnModel().getColumn(7).setCellRenderer(new BadgeRenderer());

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    onOpenDetails();
                }
            }
        });

        buildUi();
        populateStaticFilters();
    }

    private void populateStaticFilters() {
        statusFilter.addItem("All Statuses");
        for (IssueStatus s : IssueStatus.values()) {
            statusFilter.addItem(s);
        }
        severityFilter.addItem("All Severities");
        for (Severity s : Severity.values()) {
            severityFilter.addItem(s);
        }
        priorityFilter.addItem("All Priorities");
        for (Priority p : Priority.values()) {
            priorityFilter.addItem(p);
        }
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 12));
        setBackground(AppColors.CANVAS_BG);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel northStack = new JPanel(new GridLayout(2, 1, 0, 8));
        northStack.setOpaque(false);

        // Action toolbar
        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actionBar.setOpaque(false);

        Role role = currentUser.getRole();
        if (role == Role.ADMIN || role == Role.TESTER) {
            JButton createBtn = ThemeManager.primaryButton("+ Report Issue");
            createBtn.addActionListener(e -> onCreateIssue());
            actionBar.add(createBtn);

            JButton editBtn = ThemeManager.secondaryButton("Edit Issue");
            editBtn.addActionListener(e -> onEditIssue());
            actionBar.add(editBtn);
        }

        JButton detailBtn = ThemeManager.primaryButton("Open / Details");
        detailBtn.addActionListener(e -> onOpenDetails());
        actionBar.add(detailBtn);

        if (role == Role.ADMIN) {
            JButton assignBtn = ThemeManager.secondaryButton("Assign / Reassign");
            assignBtn.addActionListener(e -> onAssignIssue());
            actionBar.add(assignBtn);

            JButton deleteBtn = ThemeManager.dangerButton("Delete Issue");
            deleteBtn.addActionListener(e -> onDeleteIssue());
            actionBar.add(deleteBtn);
        }

        if (role == Role.DEVELOPER) {
            JButton myIssuesBtn = ThemeManager.secondaryButton("My Assigned Issues");
            myIssuesBtn.addActionListener(e -> selectMyAssignedFilter());
            actionBar.add(myIssuesBtn);
        }

        // Filter bar
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterBar.setOpaque(false);
        filterBar.add(new JLabel("Search (ID/Title):"));
        filterBar.add(searchField);
        filterBar.add(projectFilter);
        filterBar.add(statusFilter);
        filterBar.add(severityFilter);
        filterBar.add(priorityFilter);
        filterBar.add(assigneeFilter);

        JButton applyBtn = ThemeManager.primaryButton("Filter");
        applyBtn.addActionListener(e -> loadIssues());
        JButton clearBtn = ThemeManager.secondaryButton("Reset");
        clearBtn.addActionListener(e -> resetFilters());
        filterBar.add(applyBtn);
        filterBar.add(clearBtn);

        northStack.add(actionBar);
        northStack.add(filterBar);

        add(northStack, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    public void refresh() {
        try {
            Object selProj = projectFilter.getSelectedItem();
            Long selProjId = selProj instanceof Project p ? p.getId() : null;
            projectFilter.removeAllItems();
            projectFilter.addItem("All Projects");
            for (Project p : projectController.getAllProjects()) {
                projectFilter.addItem(p);
                if (selProjId != null && p.getId() == selProjId) {
                    projectFilter.setSelectedItem(p);
                }
            }

            Object selAssig = assigneeFilter.getSelectedItem();
            Long selAssigId = selAssig instanceof User u ? u.getId() : null;
            assigneeFilter.removeAllItems();
            assigneeFilter.addItem("All Assignees");
            assigneeFilter.addItem("Unassigned");
            for (User dev : userController.getActiveDevelopers()) {
                assigneeFilter.addItem(dev);
                if (selAssigId != null && dev.getId() == selAssigId) {
                    assigneeFilter.setSelectedItem(dev);
                }
            }

            loadIssues();
        } catch (Exception ex) {
            ThemeManager.showError(this, ex);
        }
    }

    private void selectMyAssignedFilter() {
        for (int i = 0; i < assigneeFilter.getItemCount(); i++) {
            if (assigneeFilter.getItemAt(i) instanceof User u && u.getId() == currentUser.getId()) {
                assigneeFilter.setSelectedIndex(i);
                break;
            }
        }
        loadIssues();
    }

    private void resetFilters() {
        searchField.setText("");
        projectFilter.setSelectedIndex(0);
        statusFilter.setSelectedIndex(0);
        severityFilter.setSelectedIndex(0);
        priorityFilter.setSelectedIndex(0);
        assigneeFilter.setSelectedIndex(0);
        loadIssues();
    }

    private void loadIssues() {
        try {
            IssueFilter filter = new IssueFilter();
            filter.setSearchQuery(searchField.getText());
            if (projectFilter.getSelectedItem() instanceof Project p) {
                filter.setProjectId(p.getId());
            }
            if (statusFilter.getSelectedItem() instanceof IssueStatus s) {
                filter.setStatus(s);
            }
            if (severityFilter.getSelectedItem() instanceof Severity sev) {
                filter.setSeverity(sev);
            }
            if (priorityFilter.getSelectedItem() instanceof Priority pri) {
                filter.setPriority(pri);
            }
            Object asg = assigneeFilter.getSelectedItem();
            if ("Unassigned".equals(asg)) {
                filter.setAssigneeId(-1L);
            } else if (asg instanceof User u) {
                filter.setAssigneeId(u.getId());
            }

            currentIssues = issueController.searchIssues(filter);
            tableModel.setRowCount(0);
            for (Issue issue : currentIssues) {
                PriorityEvaluation eval = issueController.evaluatePriority(issue);
                tableModel.addRow(new Object[]{
                        issue.getIssueCode(),
                        issue.getTitle(),
                        issue.getProjectKey(),
                        issue.getIssueType().getDisplayName(),
                        issue.getSeverity(),
                        issue.getPriority(),
                        eval.getAttentionLevel(),
                        issue.getStatus(),
                        issue.getAssigneeName() != null ? issue.getAssigneeName() : "Unassigned",
                        DateUtil.formatDate(issue.getDueDate())
                });
            }
        } catch (Exception ex) {
            ThemeManager.showError(this, ex);
        }
    }

    private Issue getSelectedIssue() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            ThemeManager.showInfo(this, "No Selection", "Please select an issue from the table.");
            return null;
        }
        return currentIssues.get(table.convertRowIndexToModel(viewRow));
    }

    private Frame getOwnerFrame() {
        return (Frame) SwingUtilities.getWindowAncestor(this);
    }

    private void onCreateIssue() {
        IssueFormDialog dialog = new IssueFormDialog(
                getOwnerFrame(), issueController, projectController, userController, currentUser, null);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            loadIssues();
        }
    }

    private void onEditIssue() {
        Issue selected = getSelectedIssue();
        if (selected == null) {
            return;
        }
        IssueFormDialog dialog = new IssueFormDialog(
                getOwnerFrame(), issueController, projectController, userController, currentUser, selected);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            loadIssues();
        }
    }

    private void onAssignIssue() {
        Issue selected = getSelectedIssue();
        if (selected == null) {
            return;
        }
        AssignIssueDialog dialog = new AssignIssueDialog(
                getOwnerFrame(), issueController, userController, selected);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            loadIssues();
        }
    }

    private void onOpenDetails() {
        Issue selected = getSelectedIssue();
        if (selected == null) {
            return;
        }
        IssueDetailDialog dialog = new IssueDetailDialog(
                getOwnerFrame(), issueController, userController, currentUser, selected.getId());
        dialog.setVisible(true);
        if (dialog.isChanged()) {
            loadIssues();
        }
    }

    private void onDeleteIssue() {
        Issue selected = getSelectedIssue();
        if (selected == null) {
            return;
        }
        if (!ThemeManager.confirm(this, "Delete Issue",
                "Permanently delete issue " + selected.getIssueCode() + " (" + selected.getTitle() + ")?")) {
            return;
        }
        try {
            issueController.deleteIssue(selected.getId());
            loadIssues();
        } catch (Exception ex) {
            ThemeManager.showError(this, ex);
        }
    }
}
