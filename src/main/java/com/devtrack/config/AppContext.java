package com.devtrack.config;

import com.devtrack.controller.AuthController;
import com.devtrack.controller.DashboardController;
import com.devtrack.controller.IssueController;
import com.devtrack.controller.ProjectController;
import com.devtrack.controller.UserController;
import com.devtrack.dao.*;
import com.devtrack.dao.impl.*;
import com.devtrack.service.*;

/**
 * Lightweight dependency wiring container assembling DAOs, Services, and Controllers.
 */
public class AppContext {

    private final ConnectionManager connectionManager;
    private final AuthController authController;
    private final UserController userController;
    private final ProjectController projectController;
    private final IssueController issueController;
    private final DashboardController dashboardController;

    public AppContext(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;

        // DAO Layer
        UserDao userDao = new UserDaoImpl(connectionManager);
        ProjectDao projectDao = new ProjectDaoImpl(connectionManager);
        ProjectMemberDao projectMemberDao = new ProjectMemberDaoImpl(connectionManager);
        IssueDao issueDao = new IssueDaoImpl(connectionManager);
        CommentDao commentDao = new CommentDaoImpl(connectionManager);
        IssueActivityDao activityDao = new IssueActivityDaoImpl(connectionManager);
        IssueAssignmentDao assignmentDao = new IssueAssignmentDaoImpl(connectionManager);
        AnalyticsDao analyticsDao = new AnalyticsDaoImpl(connectionManager);

        // Service Layer
        AuthorizationService authorizationService = new AuthorizationService();
        AuthService authService = new AuthService(userDao);
        UserService userService = new UserService(userDao, authorizationService);
        ProjectService projectService = new ProjectService(
                connectionManager, projectDao, projectMemberDao, userDao, authorizationService);
        IssueService issueService = new IssueService(
                connectionManager, issueDao, projectDao, userDao, activityDao, assignmentDao, authorizationService);
        CommentService commentService = new CommentService(
                connectionManager, commentDao, issueDao, activityDao, authorizationService);
        PriorityEngine priorityEngine = new PriorityEngine();
        AnalyticsService analyticsService = new AnalyticsService(analyticsDao, authorizationService);

        // Controller Layer
        this.authController = new AuthController(authService, userService);
        this.userController = new UserController(authService, userService);
        this.projectController = new ProjectController(authService, projectService);
        this.issueController = new IssueController(authService, issueService, commentService, priorityEngine);
        this.dashboardController = new DashboardController(authService, analyticsService);
    }

    public ConnectionManager getConnectionManager() {
        return connectionManager;
    }

    public AuthController getAuthController() {
        return authController;
    }

    public UserController getUserController() {
        return userController;
    }

    public ProjectController getProjectController() {
        return projectController;
    }

    public IssueController getIssueController() {
        return issueController;
    }

    public DashboardController getDashboardController() {
        return dashboardController;
    }
}
