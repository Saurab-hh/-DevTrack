package com.devtrack.service;

import com.devtrack.config.ConnectionManager;
import com.devtrack.dao.ProjectDao;
import com.devtrack.dao.ProjectMemberDao;
import com.devtrack.dao.UserDao;
import com.devtrack.exception.EntityNotFoundException;
import com.devtrack.exception.ValidationException;
import com.devtrack.model.Project;
import com.devtrack.model.ProjectMember;
import com.devtrack.model.User;
import com.devtrack.model.enums.ProjectRole;
import com.devtrack.model.enums.ProjectStatus;
import com.devtrack.model.enums.Role;
import com.devtrack.util.InputValidator;

import java.time.LocalDate;
import java.util.List;

/**
 * Manages projects, team memberships, and project progress visibility.
 */
public class ProjectService {

    private final ConnectionManager connectionManager;
    private final ProjectDao projectDao;
    private final ProjectMemberDao memberDao;
    private final UserDao userDao;
    private final AuthorizationService authz;

    public ProjectService(
            ConnectionManager connectionManager,
            ProjectDao projectDao,
            ProjectMemberDao memberDao,
            UserDao userDao,
            AuthorizationService authz) {
        this.connectionManager = connectionManager;
        this.projectDao = projectDao;
        this.memberDao = memberDao;
        this.userDao = userDao;
        this.authz = authz;
    }

    public Project createProject(
            User actor,
            String projectKey,
            String name,
            String description,
            ProjectStatus status,
            LocalDate startDate,
            LocalDate targetEndDate) {
        authz.requireAdmin(actor);

        String validKey = InputValidator.validateProjectKey(projectKey);
        String validName = InputValidator.requireNonBlank(name, "Project name", 120);
        ProjectStatus validStatus = status != null ? status : ProjectStatus.ACTIVE;
        InputValidator.validateDateRange(startDate, targetEndDate, "Start date", "Target end date");

        if (projectDao.findByKey(validKey).isPresent()) {
            throw new ValidationException("Project key '" + validKey + "' already exists.");
        }

        Project project = new Project();
        project.setProjectKey(validKey);
        project.setName(validName);
        project.setDescription(description != null ? description.trim() : "");
        project.setStatus(validStatus);
        project.setStartDate(startDate);
        project.setTargetEndDate(targetEndDate);
        project.setCreatedBy(actor.getId());

        return connectionManager.executeInTransaction(conn -> {
            Project created = projectDao.create(conn, project);
            ProjectMember creatorMember = new ProjectMember();
            creatorMember.setProjectId(created.getId());
            creatorMember.setUserId(actor.getId());
            creatorMember.setProjectRole(ProjectRole.MANAGER);
            memberDao.addMember(conn, creatorMember);
            return created;
        });
    }

    public Project updateProject(
            User actor,
            long projectId,
            String projectKey,
            String name,
            String description,
            ProjectStatus status,
            LocalDate startDate,
            LocalDate targetEndDate) {
        authz.requireAdmin(actor);

        Project existing = projectDao.findById(projectId)
                .orElseThrow(() -> new EntityNotFoundException("Project not found."));

        String validKey = InputValidator.validateProjectKey(projectKey);
        String validName = InputValidator.requireNonBlank(name, "Project name", 120);
        ProjectStatus validStatus = InputValidator.requireNonNull(status, "Project status");
        InputValidator.validateDateRange(startDate, targetEndDate, "Start date", "Target end date");

        projectDao.findByKey(validKey).ifPresent(other -> {
            if (other.getId() != projectId) {
                throw new ValidationException("Project key '" + validKey + "' is already used.");
            }
        });

        existing.setProjectKey(validKey);
        existing.setName(validName);
        existing.setDescription(description != null ? description.trim() : "");
        existing.setStatus(validStatus);
        existing.setStartDate(startDate);
        existing.setTargetEndDate(targetEndDate);
        projectDao.update(existing);
        return projectDao.findById(projectId).orElse(existing);
    }

    public void deleteProject(User actor, long projectId) {
        authz.requireAdmin(actor);
        projectDao.findById(projectId)
                .orElseThrow(() -> new EntityNotFoundException("Project not found."));
        projectDao.deleteById(projectId);
    }

    public ProjectMember addMember(User actor, long projectId, long userId, ProjectRole projectRole) {
        authz.requireAdmin(actor);
        projectDao.findById(projectId)
                .orElseThrow(() -> new EntityNotFoundException("Project not found."));
        User targetUser = userDao.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found."));

        if (!targetUser.isActive()) {
            throw new ValidationException("Cannot add an inactive user to a project.");
        }
        if (memberDao.isMember(projectId, userId)) {
            throw new ValidationException(targetUser.getFullName() + " is already a member of this project.");
        }

        ProjectRole role = projectRole != null ? projectRole : mapDefaultProjectRole(targetUser.getRole());
        ProjectMember member = new ProjectMember();
        member.setProjectId(projectId);
        member.setUserId(userId);
        member.setProjectRole(role);
        return memberDao.addMember(member);
    }

    public void removeMember(User actor, long projectId, long userId) {
        authz.requireAdmin(actor);
        if (!memberDao.isMember(projectId, userId)) {
            throw new EntityNotFoundException("User is not a member of this project.");
        }
        memberDao.removeMember(projectId, userId);
    }

    public List<Project> getVisibleProjects(User actor) {
        authz.requireAuthenticated(actor);
        if (actor.getRole() == Role.ADMIN) {
            return projectDao.findAll();
        }
        return projectDao.findByMemberUserId(actor.getId());
    }

    public List<Project> getAllProjects(User actor) {
        authz.requireAuthenticated(actor);
        return projectDao.findAll();
    }

    public Project getProjectById(User actor, long projectId) {
        authz.requireAuthenticated(actor);
        return projectDao.findById(projectId)
                .orElseThrow(() -> new EntityNotFoundException("Project not found."));
    }

    public List<ProjectMember> getProjectMembers(User actor, long projectId) {
        authz.requireAuthenticated(actor);
        return memberDao.findByProjectId(projectId);
    }

    private ProjectRole mapDefaultProjectRole(Role role) {
        return switch (role) {
            case ADMIN -> ProjectRole.MANAGER;
            case DEVELOPER -> ProjectRole.DEVELOPER;
            case TESTER -> ProjectRole.TESTER;
        };
    }
}
