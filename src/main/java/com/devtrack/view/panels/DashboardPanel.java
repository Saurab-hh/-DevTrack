package com.devtrack.view.panels;

import com.devtrack.controller.DashboardController;
import com.devtrack.controller.ProjectController;
import com.devtrack.model.Project;
import com.devtrack.model.dto.DashboardMetrics;
import com.devtrack.model.dto.DeveloperWorkload;
import com.devtrack.model.dto.ProjectStats;
import com.devtrack.model.enums.IssueStatus;
import com.devtrack.model.enums.Severity;
import com.devtrack.view.components.KpiCard;
import com.devtrack.view.theme.AppColors;
import com.devtrack.view.theme.BadgeRenderer;
import com.devtrack.view.theme.ThemeManager;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.Map;

/**
 * Analytics dashboard displaying KPI cards, JFreeChart charts, developer workload, and project statistics.
 */
public class DashboardPanel extends JPanel {

    private final DashboardController dashboardController;
    private final ProjectController projectController;

    private final JComboBox<Object> projectFilterBox = new JComboBox<>();
    private final KpiCard totalCard = new KpiCard("Total Issues", AppColors.PRIMARY);
    private final KpiCard openCard = new KpiCard("Open / Reopened", new Color(59, 130, 246));
    private final KpiCard inProgressCard = new KpiCard("In Progress", new Color(245, 158, 11));
    private final KpiCard resolvedCard = new KpiCard("Resolved / Closed", new Color(16, 185, 129));
    private final KpiCard criticalCard = new KpiCard("Critical Active Bugs", new Color(239, 68, 68));
    private final KpiCard avgResCard = new KpiCard("Avg Resolution Time", new Color(139, 92, 246));

    private final JPanel chartsRow = new JPanel(new GridLayout(1, 2, 14, 0));
    private final DefaultTableModel devModel;
    private final DefaultTableModel projectStatsModel;

    public DashboardPanel(DashboardController dashboardController, ProjectController projectController) {
        this.dashboardController = dashboardController;
        this.projectController = projectController;

        this.devModel = new DefaultTableModel(
                new Object[]{"Developer", "Total Assigned", "Active", "Resolved / Closed", "Critical Active"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        this.projectStatsModel = new DefaultTableModel(
                new Object[]{"Key", "Project", "Status", "Total", "Open", "In Progress", "Done", "Critical Bugs", "Avg Res (hrs)", "Progress"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        buildUi();
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 14));
        setBackground(AppColors.CANVAS_BG);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        // Filter bar
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        topBar.setOpaque(false);
        topBar.add(new JLabel("Scope:"));
        projectFilterBox.setPreferredSize(new Dimension(240, 32));
        projectFilterBox.addActionListener(e -> loadMetricsOnly());
        topBar.add(projectFilterBox);

        JButton refreshBtn = ThemeManager.secondaryButton("Refresh Analytics");
        refreshBtn.addActionListener(e -> refresh());
        topBar.add(refreshBtn);
        add(topBar, BorderLayout.NORTH);

        // Main scrollable body
        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setOpaque(false);

        JPanel kpiGrid = new JPanel(new GridLayout(1, 6, 12, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.add(totalCard);
        kpiGrid.add(openCard);
        kpiGrid.add(inProgressCard);
        kpiGrid.add(resolvedCard);
        kpiGrid.add(criticalCard);
        kpiGrid.add(avgResCard);
        content.add(kpiGrid, BorderLayout.NORTH);

        chartsRow.setOpaque(false);
        chartsRow.setPreferredSize(new Dimension(900, 270));
        content.add(chartsRow, BorderLayout.CENTER);

        // Tables row
        JPanel tablesRow = new JPanel(new GridLayout(1, 2, 14, 0));
        tablesRow.setOpaque(false);
        tablesRow.setPreferredSize(new Dimension(900, 220));

        JTable devTable = new JTable(devModel);
        ThemeManager.styleTable(devTable);
        JScrollPane devScroll = new JScrollPane(devTable);
        devScroll.setBorder(BorderFactory.createTitledBorder("Issues Assigned to Each Developer"));

        JTable projTable = new JTable(projectStatsModel);
        ThemeManager.styleTable(projTable);
        projTable.getColumnModel().getColumn(2).setCellRenderer(new BadgeRenderer());
        JScrollPane projScroll = new JScrollPane(projTable);
        projScroll.setBorder(BorderFactory.createTitledBorder("Project-Wise Issue Statistics"));

        tablesRow.add(devScroll);
        tablesRow.add(projScroll);
        content.add(tablesRow, BorderLayout.SOUTH);

        add(content, BorderLayout.CENTER);
    }

    public void refresh() {
        try {
            Object selected = projectFilterBox.getSelectedItem();
            Long selectedId = selected instanceof Project p ? p.getId() : null;

            projectFilterBox.removeActionListener(projectFilterBox.getActionListeners()[0]);
            projectFilterBox.removeAllItems();
            projectFilterBox.addItem("All Projects");
            for (Project p : projectController.getAllProjects()) {
                projectFilterBox.addItem(p);
                if (selectedId != null && p.getId() == selectedId) {
                    projectFilterBox.setSelectedItem(p);
                }
            }
            projectFilterBox.addActionListener(e -> loadMetricsOnly());

            loadMetricsOnly();
        } catch (Exception ex) {
            ThemeManager.showError(this, ex);
        }
    }

    private void loadMetricsOnly() {
        try {
            Object selected = projectFilterBox.getSelectedItem();
            Long projectId = selected instanceof Project p ? p.getId() : null;

            DashboardMetrics m = dashboardController.getMetrics(projectId);
            totalCard.setMetric(String.valueOf(m.getTotalIssues()), m.getOverdueIssues() + " overdue active");
            openCard.setMetric(
                    String.valueOf(m.getOpenIssues() + m.getReopenedIssues()),
                    m.getReopenedIssues() + " reopened"
            );
            inProgressCard.setMetric(String.valueOf(m.getInProgressIssues()), "Active work");
            resolvedCard.setMetric(
                    String.valueOf(m.getResolvedIssues() + m.getClosedIssues()),
                    m.getClosedIssues() + " verified closed"
            );
            criticalCard.setMetric(String.valueOf(m.getCriticalBugs()), "Unresolved critical bugs");
            avgResCard.setMetric(String.format("%.1f h", m.getAverageResolutionHours()), "Created to resolved");

            List<DeveloperWorkload> workload = dashboardController.getDeveloperWorkload(projectId);
            devModel.setRowCount(0);
            for (DeveloperWorkload dw : workload) {
                devModel.addRow(new Object[]{
                        dw.getDeveloperName(),
                        dw.getTotalAssigned(),
                        dw.getActiveIssues(),
                        dw.getResolvedIssues(),
                        dw.getCriticalIssues()
                });
            }

            List<ProjectStats> stats = dashboardController.getProjectStats();
            projectStatsModel.setRowCount(0);
            for (ProjectStats ps : stats) {
                projectStatsModel.addRow(new Object[]{
                        ps.getProjectKey(),
                        ps.getProjectName(),
                        ps.getStatus(),
                        ps.getTotalIssues(),
                        ps.getOpenIssues(),
                        ps.getInProgressIssues(),
                        ps.getResolvedOrClosedIssues(),
                        ps.getCriticalBugs(),
                        String.format("%.1f", ps.getAvgResolutionHours()),
                        ps.getCompletionPercent() + "%"
                });
            }

            rebuildCharts(projectId, workload);
        } catch (Exception ex) {
            ThemeManager.showError(this, ex);
        }
    }

    private void rebuildCharts(Long projectId, List<DeveloperWorkload> workload) {
        chartsRow.removeAll();

        // 1. Status distribution pie chart
        DefaultPieDataset<String> statusDataset = new DefaultPieDataset<>();
        Map<IssueStatus, Integer> statusDist = dashboardController.getStatusDistribution(projectId);
        for (Map.Entry<IssueStatus, Integer> entry : statusDist.entrySet()) {
            if (entry.getValue() > 0) {
                statusDataset.setValue(entry.getKey().getDisplayName() + " (" + entry.getValue() + ")", entry.getValue());
            }
        }
        JFreeChart statusChart = ChartFactory.createPieChart("Issues by Status", statusDataset, true, true, false);
        statusChart.setBackgroundPaint(Color.WHITE);
        PiePlot<?> piePlot = (PiePlot<?>) statusChart.getPlot();
        piePlot.setBackgroundPaint(Color.WHITE);
        piePlot.setOutlineVisible(false);

        // 2. Severity + Developer workload bar chart
        DefaultCategoryDataset barDataset = new DefaultCategoryDataset();
        if (!workload.isEmpty()) {
            for (DeveloperWorkload dw : workload) {
                barDataset.addValue(dw.getActiveIssues(), "Active", dw.getDeveloperName());
                barDataset.addValue(dw.getResolvedIssues(), "Resolved/Closed", dw.getDeveloperName());
            }
        } else {
            Map<Severity, Integer> sevDist = dashboardController.getSeverityDistribution(projectId);
            for (Map.Entry<Severity, Integer> entry : sevDist.entrySet()) {
                barDataset.addValue(entry.getValue(), "Issues", entry.getKey().getDisplayName());
            }
        }
        String barTitle = !workload.isEmpty() ? "Developer Issue Workload" : "Issues by Severity";
        JFreeChart barChart = ChartFactory.createBarChart(
                barTitle, "", "Count", barDataset, PlotOrientation.VERTICAL, true, true, false);
        barChart.setBackgroundPaint(Color.WHITE);
        CategoryPlot catPlot = barChart.getCategoryPlot();
        catPlot.setBackgroundPaint(Color.WHITE);
        catPlot.setRangeGridlinePaint(AppColors.BORDER);

        ChartPanel leftPanel = new ChartPanel(statusChart);
        leftPanel.setBorder(BorderFactory.createLineBorder(AppColors.BORDER));
        ChartPanel rightPanel = new ChartPanel(barChart);
        rightPanel.setBorder(BorderFactory.createLineBorder(AppColors.BORDER));

        chartsRow.add(leftPanel);
        chartsRow.add(rightPanel);
        chartsRow.revalidate();
        chartsRow.repaint();
    }
}
