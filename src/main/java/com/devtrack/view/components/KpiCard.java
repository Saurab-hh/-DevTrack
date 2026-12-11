package com.devtrack.view.components;

import com.devtrack.view.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;

/**
 * Reusable KPI summary card for the DevTrack dashboard.
 */
public class KpiCard extends JPanel {

    private final JLabel valueLabel = new JLabel("0");
    private final JLabel subtitleLabel = new JLabel(" ");

    public KpiCard(String title, Color accentColor) {
        setLayout(new BorderLayout(0, 6));
        setBackground(AppColors.CARD_BG);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(3, 1, 1, 1, accentColor),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)
        ));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        titleLabel.setForeground(AppColors.TEXT_SECONDARY);

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 26));
        valueLabel.setForeground(AppColors.TEXT_PRIMARY);

        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        subtitleLabel.setForeground(AppColors.TEXT_SECONDARY);

        add(titleLabel, BorderLayout.NORTH);
        add(valueLabel, BorderLayout.CENTER);
        add(subtitleLabel, BorderLayout.SOUTH);
    }

    public void setMetric(String value, String subtitle) {
        valueLabel.setText(value);
        subtitleLabel.setText(subtitle != null ? subtitle : " ");
    }
}
