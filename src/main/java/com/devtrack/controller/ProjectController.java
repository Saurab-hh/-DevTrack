package com.devtrack.controller;

import com.devtrack.model.Project;
import com.devtrack.model.ProjectMember;
import com.devtrack.model.enums.ProjectRole;
import com.devtrack.model.enums.ProjectStatus;
import com.devtrack.service.AuthService;
import com.devtrack.service.ProjectService;

import java.time.LocalDate;
import java.util.List;

/**
 * Controller mediating project management and team membership views.
 */
public class ProjectController {

    private final AuthService authService;
    private final ProjectService projectService;

    public ProjectController(AuthService authService, ProjectService projectService) {
        this.authService = authService;
        this.projectService = projectService;
    }

    public List<Project> getVisibleProjects() {
        return projectService.getVisibleProjects(authService.getCurrentUser());
    }

    public List<Project> getAllProjects() {
        return projectService.getAllProjects(authService.getCurrentUser());
    }

    public Project getProjectById(long projectId) {
        return projectService.getProjectById(authService.getCurrentUser(), projectId);
    }

    public Project createProject(
            String key,
            String name,
            String description,
            ProjectStatus status,
            LocalDate startDate,
            LocalDate targetEndDate) {
        return projectService.createProject(
                authService.getCurrentUser(), key, name, description, status, startDate, targetEndDate);
    }

    public Project updateProject(
            long projectId,
            String key,
            String name,
            String description,
            ProjectStatus status,
            LocalDate startDate,
            LocalDate targetEndDate) {
        return projectService.updateProject(
                authService.getCurrentUser(), projectId, key, name, description, status, startDate, targetEndDate);
    }

    public void deleteProject(long projectId) {
        projectService.deleteProject(authService.getCurrentUser(), projectId);
    }

    public List<ProjectMember> getMembers(long projectId) {
        return projectService.getProjectMembers(authService.getCurrentUser(), projectId);
    }

    public ProjectMember addMember(long projectId, long userId, ProjectRole projectRole) {
        return projectService.addMember(authService.getCurrentUser(), projectId, userId, projectRole);
    }

    public void removeMember(long projectId, long userId) {
        projectService.removeMember(authService.getCurrentUser(), projectId, userId);
    }
}
