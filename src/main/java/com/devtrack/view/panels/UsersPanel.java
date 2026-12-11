package com.devtrack.view.panels;

import com.devtrack.controller.UserController;
import com.devtrack.model.User;
import com.devtrack.util.DateUtil;
import com.devtrack.view.dialogs.UserFormDialog;
import com.devtrack.view.theme.AppColors;
import com.devtrack.view.theme.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.util.List;

/**
 * Admin-only panel for creating and managing DevTrack team member accounts.
 */
public class UsersPanel extends JPanel {

    private final UserController userController;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private List<User> users = List.of();

    public UsersPanel(UserController userController) {
        this.userController = userController;
        this.tableModel = new DefaultTableModel(
                new Object[]{"ID", "Username", "Full Name", "Email", "Role", "Status", "Created"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        this.table = new JTable(tableModel);
        ThemeManager.styleTable(table);
        buildUi();
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 12));
        setBackground(AppColors.CANVAS_BG);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);

        JButton addBtn = ThemeManager.primaryButton("+ Add User");
        addBtn.addActionListener(e -> onAdd());
        JButton editBtn = ThemeManager.secondaryButton("Edit User");
        editBtn.addActionListener(e -> onEdit());
        JButton refreshBtn = ThemeManager.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refresh());

        toolbar.add(addBtn);
        toolbar.add(editBtn);
        toolbar.add(refreshBtn);

        add(toolbar, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    public void refresh() {
        try {
            users = userController.getAllUsers();
            tableModel.setRowCount(0);
            for (User u : users) {
                tableModel.addRow(new Object[]{
                        u.getId(),
                        u.getUsername(),
                        u.getFullName(),
                        u.getEmail(),
                        u.getRole().getDisplayName(),
                        u.isActive() ? "Active" : "Inactive",
                        DateUtil.formatDateTime(u.getCreatedAt())
                });
            }
        } catch (Exception ex) {
            ThemeManager.showError(this, ex);
        }
    }

    private void onAdd() {
        UserFormDialog dialog = new UserFormDialog((Frame) SwingUtilities.getWindowAncestor(this), userController, null);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refresh();
        }
    }

    private void onEdit() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            ThemeManager.showInfo(this, "No Selection", "Please select a user to edit.");
            return;
        }
        User selected = users.get(table.convertRowIndexToModel(viewRow));
        UserFormDialog dialog = new UserFormDialog((Frame) SwingUtilities.getWindowAncestor(this), userController, selected);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refresh();
        }
    }
}
