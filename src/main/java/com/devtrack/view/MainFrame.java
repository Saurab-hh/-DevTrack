package com.devtrack.view;

import com.devtrack.config.AppContext;
import com.devtrack.model.User;
import com.devtrack.model.enums.Role;
import com.devtrack.view.panels.DashboardPanel;
import com.devtrack.view.panels.IssuesPanel;
import com.devtrack.view.panels.ProjectsPanel;
import com.devtrack.view.panels.UsersPanel;
import com.devtrack.view.theme.AppColors;
import com.devtrack.view.theme.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Primary application window with modern sidebar navigation and role-aware views.
 */
public class MainFrame extends JFrame {

    private static final String CARD_DASHBOARD = "DASHBOARD";
    private static final String CARD_PROJECTS = "PROJECTS";
    private static final String CARD_ISSUES = "ISSUES";
    private static final String CARD_USERS = "USERS";

    private final AppContext appContext;
    private final User currentUser;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentCards = new JPanel(cardLayout);
    private final JLabel pageTitleLabel = new JLabel("Dashboard");
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();

    private final DashboardPanel dashboardPanel;
    private final ProjectsPanel projectsPanel;
    private final IssuesPanel issuesPanel;
    private UsersPanel usersPanel;

    public MainFrame(AppContext appContext, User currentUser) {
        this.appContext = appContext;
        this.currentUser = currentUser;

        this.dashboardPanel = new DashboardPanel(
                appContext.getDashboardController(), appContext.getProjectController());
        this.projectsPanel = new ProjectsPanel(
                appContext.getProjectController(), appContext.getUserController(), currentUser);
        this.issuesPanel = new IssuesPanel(
                appContext.getIssueController(), appContext.getProjectController(),
                appContext.getUserController(), currentUser);
        if (currentUser.getRole() == Role.ADMIN) {
            this.usersPanel = new UsersPanel(appContext.getUserController());
        }

        setTitle("DevTrack - Developer Bug & Issue Tracking System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1220, 760));
        buildUi();
        navigateTo(CARD_DASHBOARD, "Dashboard");
        setLocationRelativeTo(null);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());

        // Sidebar
        JPanel sidebar = new JPanel();
        sidebar.setPreferredSize(new Dimension(225, 760));
        sidebar.setBackground(AppColors.SIDEBAR_BG);
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(BorderFactory.createEmptyBorder(20, 14, 20, 14));

        JLabel brand = new JLabel("DevTrack");
        brand.setFont(new Font("Segoe UI", Font.BOLD, 22));
        brand.setForeground(Color.WHITE);
        brand.setBorder(BorderFactory.createEmptyBorder(0, 8, 22, 8));
        sidebar.add(brand);

        addNavButton(sidebar, CARD_DASHBOARD, "Dashboard");
        addNavButton(sidebar, CARD_PROJECTS, "Projects");
        addNavButton(sidebar, CARD_ISSUES, "Issues");
        if (currentUser.getRole() == Role.ADMIN) {
            addNavButton(sidebar, CARD_USERS, "Team & Users");
        }

        sidebar.add(Box.createVerticalGlue());

        JLabel userFooter = new JLabel("<html><div style='color:#94A3B8;font-size:11px;'>Signed in as</div>"
                + "<div style='color:#F8FAFC;font-weight:bold;'>" + currentUser.getFullName() + "</div>"
                + "<div style='color:#CBD5E1;font-size:11px;'>" + currentUser.getRole().getDisplayName() + "</div></html>");
        userFooter.setBorder(BorderFactory.createEmptyBorder(8, 8, 12, 8));
        sidebar.add(userFooter);

        JButton logoutBtn = ThemeManager.secondaryButton("Logout");
        logoutBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        logoutBtn.addActionListener(e -> onLogout());
        sidebar.add(logoutBtn);

        // Main Area (Header + Content Cards)
        JPanel mainArea = new JPanel(new BorderLayout());
        mainArea.setBackground(AppColors.CANVAS_BG);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, AppColors.BORDER),
                BorderFactory.createEmptyBorder(14, 20, 14, 20)
        ));

        pageTitleLabel.setFont(ThemeManager.TITLE_FONT);
        pageTitleLabel.setForeground(AppColors.TEXT_PRIMARY);
        header.add(pageTitleLabel, BorderLayout.WEST);

        JPanel roleBadgeWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        roleBadgeWrap.setOpaque(false);
        JLabel rolePill = new JLabel(currentUser.getRole().getDisplayName());
        rolePill.setOpaque(true);
        rolePill.setBackground(AppColors.INFO_BG);
        rolePill.setForeground(AppColors.INFO_FG);
        rolePill.setFont(new Font("Segoe UI", Font.BOLD, 12));
        rolePill.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        roleBadgeWrap.add(rolePill);
        header.add(roleBadgeWrap, BorderLayout.EAST);

        contentCards.add(dashboardPanel, CARD_DASHBOARD);
        contentCards.add(projectsPanel, CARD_PROJECTS);
        contentCards.add(issuesPanel, CARD_ISSUES);
        if (usersPanel != null) {
            contentCards.add(usersPanel, CARD_USERS);
        }

        mainArea.add(header, BorderLayout.NORTH);
        mainArea.add(contentCards, BorderLayout.CENTER);

        root.add(sidebar, BorderLayout.WEST);
        root.add(mainArea, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void addNavButton(JPanel sidebar, String cardKey, String label) {
        JButton btn = new JButton(label);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setForeground(AppColors.SIDEBAR_TEXT);
        btn.setBackground(AppColors.SIDEBAR_BG);
        btn.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> navigateTo(cardKey, label));

        navButtons.put(cardKey, btn);
        sidebar.add(btn);
        sidebar.add(Box.createVerticalStrut(6));
    }

    private void navigateTo(String cardKey, String title) {
        pageTitleLabel.setText(title);
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(cardKey);
            entry.getValue().setBackground(active ? AppColors.SIDEBAR_ACTIVE : AppColors.SIDEBAR_BG);
            entry.getValue().setForeground(active ? Color.WHITE : AppColors.SIDEBAR_TEXT);
        }

        cardLayout.show(contentCards, cardKey);
        switch (cardKey) {
            case CARD_DASHBOARD -> dashboardPanel.refresh();
            case CARD_PROJECTS -> projectsPanel.refresh();
            case CARD_ISSUES -> issuesPanel.refresh();
            case CARD_USERS -> {
                if (usersPanel != null) {
                    usersPanel.refresh();
                }
            }
            default -> { }
        }
    }

    private void onLogout() {
        appContext.getAuthController().logout();
        dispose();
        new LoginFrame(appContext).setVisible(true);
    }
}
