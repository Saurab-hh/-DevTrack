package com.devtrack.view.dialogs;

import com.devtrack.controller.IssueController;
import com.devtrack.controller.UserController;
import com.devtrack.model.Comment;
import com.devtrack.model.Issue;
import com.devtrack.model.IssueActivity;
import com.devtrack.model.IssueAssignment;
import com.devtrack.model.User;
import com.devtrack.model.dto.PriorityEvaluation;
import com.devtrack.model.enums.IssueStatus;
import com.devtrack.model.enums.Role;
import com.devtrack.util.DateUtil;
import com.devtrack.view.theme.AppColors;
import com.devtrack.view.theme.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.util.List;

/**
 * Detailed view of a single issue including workflow transitions, rule-based priority breakdown,
 * comments, chronological activity history, and assignment history.
 */
public class IssueDetailDialog extends JDialog {

    private final Frame owner;
    private final IssueController issueController;
    private final UserController userController;
    private final User currentUser;
    private Issue issue;
    private boolean changed;

    private final JLabel headerTitleLabel = new JLabel();
    private final JLabel metaLineLabel = new JLabel();
    private final JLabel priorityRuleLabel = new JLabel();
    private final JTextArea descriptionArea = new JTextArea(4, 40);
    private final JTextArea resolutionArea = new JTextArea(3, 40);
    private final JPanel workflowBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));

    private final JTextArea commentsDisplay = new JTextArea(8, 40);
    private final JTextArea newCommentArea = new JTextArea(3, 40);
    private final DefaultTableModel activityModel;
    private final DefaultTableModel assignmentModel;

    public IssueDetailDialog(
            Frame owner,
            IssueController issueController,
            UserController userController,
            User currentUser,
            long issueId) {
        super(owner, "Issue Details", true);
        this.owner = owner;
        this.issueController = issueController;
        this.userController = userController;
        this.currentUser = currentUser;
        this.issue = issueController.getIssueById(issueId);

        this.activityModel = new DefaultTableModel(
                new Object[]{"Time", "Actor", "Role", "Action", "Field", "Old -> New", "Details"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        this.assignmentModel = new DefaultTableModel(
                new Object[]{"Developer", "Assigned By", "Assigned At", "Unassigned At", "Notes"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        buildUi();
        refreshAll();
        setPreferredSize(new Dimension(920, 720));
        pack();
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        setLayout(new BorderLayout(12, 12));
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        // Top summary card
        JPanel topCard = new JPanel(new BorderLayout(8, 8));
        topCard.setBackground(AppColors.CARD_BG);
        topCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.BORDER),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)
        ));

        headerTitleLabel.setFont(new Font("Segoe UI", Font.BOLD, 17));
        metaLineLabel.setFont(ThemeManager.SMALL_FONT);
        metaLineLabel.setForeground(AppColors.TEXT_SECONDARY);
        priorityRuleLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        priorityRuleLabel.setForeground(AppColors.PRIMARY_DARK);

        JPanel headerStack = new JPanel(new GridLayout(3, 1, 2, 4));
        headerStack.setOpaque(false);
        headerStack.add(headerTitleLabel);
        headerStack.add(metaLineLabel);
        headerStack.add(priorityRuleLabel);
        topCard.add(headerStack, BorderLayout.NORTH);

        JPanel textAreas = new JPanel(new GridLayout(1, 2, 10, 0));
        textAreas.setOpaque(false);

        descriptionArea.setEditable(false);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        JScrollPane descScroll = new JScrollPane(descriptionArea);
        descScroll.setBorder(BorderFactory.createTitledBorder("Description"));

        resolutionArea.setEditable(false);
        resolutionArea.setLineWrap(true);
        resolutionArea.setWrapStyleWord(true);
        JScrollPane resScroll = new JScrollPane(resolutionArea);
        resScroll.setBorder(BorderFactory.createTitledBorder("Resolution Details"));

        textAreas.add(descScroll);
        textAreas.add(resScroll);
        topCard.add(textAreas, BorderLayout.CENTER);

        workflowBar.setOpaque(false);
        topCard.add(workflowBar, BorderLayout.SOUTH);
        root.add(topCard, BorderLayout.NORTH);

        // Tabs: Comments, Activity History, Assignment History
        JTabbedPane tabs = new JTabbedPane();

        JPanel commentsPanel = new JPanel(new BorderLayout(8, 8));
        commentsPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        commentsDisplay.setEditable(false);
        commentsDisplay.setLineWrap(true);
        commentsDisplay.setWrapStyleWord(true);
        commentsPanel.add(new JScrollPane(commentsDisplay), BorderLayout.CENTER);

        JPanel commentComposer = new JPanel(new BorderLayout(8, 4));
        newCommentArea.setLineWrap(true);
        newCommentArea.setWrapStyleWord(true);
        JScrollPane newCommentScroll = new JScrollPane(newCommentArea);
        newCommentScroll.setBorder(BorderFactory.createTitledBorder("Add a Comment"));
        JButton postCommentBtn = ThemeManager.primaryButton("Post Comment");
        postCommentBtn.addActionListener(e -> onPostComment());
        JPanel postBtnWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        postBtnWrap.add(postCommentBtn);
        commentComposer.add(newCommentScroll, BorderLayout.CENTER);
        commentComposer.add(postBtnWrap, BorderLayout.EAST);
        commentsPanel.add(commentComposer, BorderLayout.SOUTH);
        tabs.addTab("Comments", commentsPanel);

        JTable activityTable = new JTable(activityModel);
        ThemeManager.styleTable(activityTable);
        tabs.addTab("Activity History", new JScrollPane(activityTable));

        JTable assignmentTable = new JTable(assignmentModel);
        ThemeManager.styleTable(assignmentTable);
        tabs.addTab("Assignment History", new JScrollPane(assignmentTable));

        root.add(tabs, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton closeBtn = ThemeManager.secondaryButton("Close");
        closeBtn.addActionListener(e -> dispose());
        footer.add(closeBtn);
        root.add(footer, BorderLayout.SOUTH);

        add(root, BorderLayout.CENTER);
    }

    private void refreshAll() {
        this.issue = issueController.getIssueById(issue.getId());
        setTitle("Issue Details - " + issue.getIssueCode());

        headerTitleLabel.setText("[" + issue.getIssueCode() + "] " + issue.getTitle());
        metaLineLabel.setText(String.format(
                "Project: %s | Type: %s | Status: %s | Severity: %s | Priority: %s | Assignee: %s | Reporter: %s | Due: %s",
                issue.getProjectName(),
                issue.getIssueType().getDisplayName(),
                issue.getStatus().getDisplayName(),
                issue.getSeverity().getDisplayName(),
                issue.getPriority().getDisplayName(),
                issue.getAssigneeName() != null ? issue.getAssigneeName() : "Unassigned",
                issue.getReporterName(),
                DateUtil.formatDate(issue.getDueDate())
        ));

        PriorityEvaluation eval = issueController.evaluatePriority(issue);
        priorityRuleLabel.setText("Rule-Based Attention: " + eval.getSummary()
                + " -> " + String.join("; ", eval.getTriggeredRules()));

        descriptionArea.setText(issue.getDescription());
        resolutionArea.setText(issue.getResolutionNotes() != null && !issue.getResolutionNotes().isBlank()
                ? issue.getResolutionNotes()
                : "No resolution recorded yet.");

        rebuildWorkflowButtons();
        loadComments();
        loadActivity();
        loadAssignments();
    }

    private void rebuildWorkflowButtons() {
        workflowBar.removeAll();
        Role role = currentUser.getRole();
        IssueStatus status = issue.getStatus();
        boolean isAdmin = role == Role.ADMIN;
        boolean isAssignedDev = role == Role.DEVELOPER
                && issue.getAssigneeId() != null
                && issue.getAssigneeId().equals(currentUser.getId());
        boolean isTester = role == Role.TESTER;

        if ((status == IssueStatus.OPEN || status == IssueStatus.REOPENED) && (isAdmin || isAssignedDev)) {
            JButton startBtn = ThemeManager.primaryButton("Start Progress");
            startBtn.addActionListener(e -> transition(IssueStatus.IN_PROGRESS, null));
            workflowBar.add(startBtn);
        }

        if ((status == IssueStatus.OPEN || status == IssueStatus.IN_PROGRESS || status == IssueStatus.REOPENED)
                && (isAdmin || isAssignedDev)) {
            JButton resolveBtn = ThemeManager.primaryButton("Mark Resolved");
            resolveBtn.addActionListener(e -> onResolve());
            workflowBar.add(resolveBtn);
        }

        if (status == IssueStatus.RESOLVED && (isAdmin || isTester)) {
            JButton closeBtn = ThemeManager.primaryButton("Verify & Close");
            closeBtn.addActionListener(e -> transition(IssueStatus.CLOSED, "Verified by " + currentUser.getFullName()));
            workflowBar.add(closeBtn);
        }

        if ((status == IssueStatus.RESOLVED || status == IssueStatus.CLOSED) && (isAdmin || isTester)) {
            JButton reopenBtn = ThemeManager.dangerButton("Reopen Issue");
            reopenBtn.addActionListener(e -> onReopen());
            workflowBar.add(reopenBtn);
        }

        if (isAdmin) {
            JButton assignBtn = ThemeManager.secondaryButton(
                    issue.getAssigneeId() == null ? "Assign Developer" : "Reassign Developer");
            assignBtn.addActionListener(e -> onAssign());
            workflowBar.add(assignBtn);
        }

        workflowBar.revalidate();
        workflowBar.repaint();
    }

    private void transition(IssueStatus target, String note) {
        try {
            issueController.transitionStatus(issue.getId(), target, note);
            changed = true;
            refreshAll();
        } catch (Exception ex) {
            ThemeManager.showError(this, ex);
        }
    }

    private void onResolve() {
        JTextArea area = new JTextArea(4, 32);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        int opt = JOptionPane.showConfirmDialog(
                this,
                new JScrollPane(area),
                "Record Resolution Details",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (opt == JOptionPane.OK_OPTION) {
            transition(IssueStatus.RESOLVED, area.getText());
        }
    }

    private void onReopen() {
        String reason = JOptionPane.showInputDialog(this, "Enter reason for reopening this issue:");
        if (reason != null) {
            transition(IssueStatus.REOPENED, reason);
        }
    }

    private void onAssign() {
        AssignIssueDialog dialog = new AssignIssueDialog(owner, issueController, userController, issue);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            changed = true;
            refreshAll();
        }
    }

    private void onPostComment() {
        try {
            issueController.addComment(issue.getId(), newCommentArea.getText());
            newCommentArea.setText("");
            changed = true;
            loadComments();
            loadActivity();
        } catch (Exception ex) {
            ThemeManager.showError(this, ex);
        }
    }

    private void loadComments() {
        List<Comment> comments = issueController.getComments(issue.getId());
        if (comments.isEmpty()) {
            commentsDisplay.setText("No comments yet. Start the conversation below.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (Comment c : comments) {
            sb.append(c.getAuthorName())
              .append(" [").append(c.getAuthorRole().getDisplayName()).append("] - ")
              .append(DateUtil.formatDateTime(c.getCreatedAt())).append("\n")
              .append(c.getBody()).append("\n")
              .append("------------------------------------------------------------\n");
        }
        commentsDisplay.setText(sb.toString());
        commentsDisplay.setCaretPosition(commentsDisplay.getDocument().getLength());
    }

    private void loadActivity() {
        activityModel.setRowCount(0);
        for (IssueActivity a : issueController.getActivityHistory(issue.getId())) {
            String transition = (a.getOldValue() != null || a.getNewValue() != null)
                    ? (a.getOldValue() != null ? a.getOldValue() : "-") + " -> "
                      + (a.getNewValue() != null ? a.getNewValue() : "-")
                    : "-";
            activityModel.addRow(new Object[]{
                    DateUtil.formatDateTime(a.getCreatedAt()),
                    a.getActorName(),
                    a.getActorRole().getDisplayName(),
                    a.getActionType().getDisplayName(),
                    a.getFieldName() != null ? a.getFieldName() : "-",
                    transition,
                    a.getDetails()
            });
        }
    }

    private void loadAssignments() {
        assignmentModel.setRowCount(0);
        for (IssueAssignment ia : issueController.getAssignmentHistory(issue.getId())) {
            assignmentModel.addRow(new Object[]{
                    ia.getAssigneeName(),
                    ia.getAssignedByName(),
                    DateUtil.formatDateTime(ia.getAssignedAt()),
                    DateUtil.formatDateTime(ia.getUnassignedAt()),
                    ia.getNotes() != null ? ia.getNotes() : "-"
            });
        }
    }

    public boolean isChanged() {
        return changed;
    }
}
