package com.devtrack.view.theme;

import com.devtrack.model.dto.PriorityEvaluation.AttentionLevel;
import com.devtrack.model.enums.IssueStatus;
import com.devtrack.model.enums.Priority;
import com.devtrack.model.enums.ProjectStatus;
import com.devtrack.model.enums.Severity;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;

/**
 * Renders enum and attention badges as clean colored pills inside Swing tables.
 */
public class BadgeRenderer extends JPanel implements TableCellRenderer {

    private final JLabel badge = new JLabel();

    public BadgeRenderer() {
        super(new FlowLayout(FlowLayout.CENTER, 4, 4));
        setOpaque(true);
        badge.setOpaque(true);
        badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        badge.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
        add(badge);
    }

    @Override
    public Component getTableCellRendererComponent(
            JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
        setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
        if (value == null) {
            badge.setText("-");
            badge.setBackground(AppColors.NEUTRAL_BG);
            badge.setForeground(AppColors.NEUTRAL_FG);
            return this;
        }

        Color bg = AppColors.NEUTRAL_BG;
        Color fg = AppColors.NEUTRAL_FG;
        String text = value.toString();

        if (value instanceof IssueStatus status) {
            text = status.getDisplayName();
            switch (status) {
                case OPEN -> { bg = AppColors.INFO_BG; fg = AppColors.INFO_FG; }
                case IN_PROGRESS -> { bg = AppColors.WARNING_BG; fg = AppColors.WARNING_FG; }
                case RESOLVED -> { bg = AppColors.SUCCESS_BG; fg = AppColors.SUCCESS_FG; }
                case CLOSED -> { bg = AppColors.NEUTRAL_BG; fg = AppColors.NEUTRAL_FG; }
                case REOPENED -> { bg = AppColors.PURPLE_BG; fg = AppColors.PURPLE_FG; }
            }
        } else if (value instanceof Severity severity) {
            text = severity.getDisplayName();
            switch (severity) {
                case CRITICAL -> { bg = AppColors.DANGER_BG; fg = AppColors.DANGER_FG; }
                case HIGH -> { bg = AppColors.WARNING_BG; fg = AppColors.WARNING_FG; }
                case MEDIUM -> { bg = AppColors.INFO_BG; fg = AppColors.INFO_FG; }
                case LOW -> { bg = AppColors.NEUTRAL_BG; fg = AppColors.NEUTRAL_FG; }
            }
        } else if (value instanceof Priority priority) {
            text = priority.getDisplayName();
            switch (priority) {
                case URGENT -> { bg = AppColors.DANGER_BG; fg = AppColors.DANGER_FG; }
                case HIGH -> { bg = AppColors.WARNING_BG; fg = AppColors.WARNING_FG; }
                case MEDIUM -> { bg = AppColors.INFO_BG; fg = AppColors.INFO_FG; }
                case LOW -> { bg = AppColors.NEUTRAL_BG; fg = AppColors.NEUTRAL_FG; }
            }
        } else if (value instanceof AttentionLevel level) {
            text = level.getLabel();
            switch (level) {
                case IMMEDIATE -> { bg = AppColors.DANGER_BG; fg = AppColors.DANGER_FG; }
                case HIGH -> { bg = AppColors.WARNING_BG; fg = AppColors.WARNING_FG; }
                case NORMAL -> { bg = AppColors.INFO_BG; fg = AppColors.INFO_FG; }
                case LOW -> { bg = AppColors.NEUTRAL_BG; fg = AppColors.NEUTRAL_FG; }
            }
        } else if (value instanceof ProjectStatus ps) {
            text = ps.getDisplayName();
            switch (ps) {
                case ACTIVE -> { bg = AppColors.SUCCESS_BG; fg = AppColors.SUCCESS_FG; }
                case ON_HOLD -> { bg = AppColors.WARNING_BG; fg = AppColors.WARNING_FG; }
                case COMPLETED -> { bg = AppColors.INFO_BG; fg = AppColors.INFO_FG; }
                case ARCHIVED -> { bg = AppColors.NEUTRAL_BG; fg = AppColors.NEUTRAL_FG; }
            }
        }

        badge.setText(text);
        badge.setBackground(bg);
        badge.setForeground(fg);
        return this;
    }
}
