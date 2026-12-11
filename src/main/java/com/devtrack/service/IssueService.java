package com.devtrack.service;

import com.devtrack.config.ConnectionManager;
import com.devtrack.dao.IssueActivityDao;
import com.devtrack.dao.IssueAssignmentDao;
import com.devtrack.dao.IssueDao;
import com.devtrack.dao.ProjectDao;
import com.devtrack.dao.UserDao;
import com.devtrack.exception.EntityNotFoundException;
import com.devtrack.exception.InvalidTransitionException;
import com.devtrack.exception.ValidationException;
import com.devtrack.model.Issue;
import com.devtrack.model.IssueActivity;
import com.devtrack.model.IssueAssignment;
import com.devtrack.model.Project;
import com.devtrack.model.User;
import com.devtrack.model.dto.IssueFilter;
import com.devtrack.model.enums.ActivityAction;
import com.devtrack.model.enums.IssueStatus;
import com.devtrack.model.enums.IssueType;
import com.devtrack.model.enums.Priority;
import com.devtrack.model.enums.Role;
import com.devtrack.model.enums.Severity;
import com.devtrack.util.InputValidator;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Core issue management service enforcing workflow transitions, RBAC, and transactional audit trails.
 */
public class IssueService {

    private static final Map<IssueStatus, Set<IssueStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(IssueStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(IssueStatus.OPEN, Set.of(IssueStatus.IN_PROGRESS, IssueStatus.RESOLVED));
        ALLOWED_TRANSITIONS.put(IssueStatus.REOPENED, Set.of(IssueStatus.IN_PROGRESS, IssueStatus.RESOLVED));
        ALLOWED_TRANSITIONS.put(IssueStatus.IN_PROGRESS, Set.of(IssueStatus.RESOLVED));
        ALLOWED_TRANSITIONS.put(IssueStatus.RESOLVED, Set.of(IssueStatus.CLOSED, IssueStatus.REOPENED));
        ALLOWED_TRANSITIONS.put(IssueStatus.CLOSED, Set.of(IssueStatus.REOPENED));
    }

    private final ConnectionManager connectionManager;
    private final IssueDao issueDao;
    private final ProjectDao projectDao;
    private final UserDao userDao;
    private final IssueActivityDao activityDao;
    private final IssueAssignmentDao assignmentDao;
    private final AuthorizationService authz;

    public IssueService(
            ConnectionManager connectionManager,
            IssueDao issueDao,
            ProjectDao projectDao,
            UserDao userDao,
            IssueActivityDao activityDao,
            IssueAssignmentDao assignmentDao,
            AuthorizationService authz) {
        this.connectionManager = connectionManager;
        this.issueDao = issueDao;
        this.projectDao = projectDao;
        this.userDao = userDao;
        this.activityDao = activityDao;
        this.assignmentDao = assignmentDao;
        this.authz = authz;
    }

    public Issue createIssue(
            User actor,
            long projectId,
            String title,
            String description,
            IssueType issueType,
            Severity severity,
            Priority priority,
            Long assigneeId,
            LocalDate dueDate) {
        authz.requireCanCreateIssue(actor);

        String validTitle = InputValidator.requireNonBlank(title, "Issue title", 200);
        String validDescription = InputValidator.requireNonBlank(description, "Description", 5000);
        IssueType validType = InputValidator.requireNonNull(issueType, "Issue type");
        Severity validSeverity = InputValidator.requireNonNull(severity, "Severity");
        Priority validPriority = InputValidator.requireNonNull(priority, "Priority");

        Project project = projectDao.findById(projectId)
                .orElseThrow(() -> new EntityNotFoundException("Selected project does not exist."));

        User assignee = null;
        if (assigneeId != null) {
            authz.requireAdmin(actor);
            assignee = validateDeveloperAssignee(assigneeId);
        }

        final User resolvedAssignee = assignee;
        long createdId = connectionManager.executeInTransaction(conn -> {
            int seq = issueDao.nextSequenceNumberForProject(conn, projectId);
            String issueCode = project.getProjectKey() + "-" + seq;

            Issue issue = new Issue();
            issue.setIssueCode(issueCode);
            issue.setProjectId(projectId);
            issue.setTitle(validTitle);
            issue.setDescription(validDescription);
            issue.setIssueType(validType);
            issue.setSeverity(validSeverity);
            issue.setPriority(validPriority);
            issue.setStatus(IssueStatus.OPEN);
            issue.setReporterId(actor.getId());
            issue.setAssigneeId(resolvedAssignee != null ? resolvedAssignee.getId() : null);
            issue.setDueDate(dueDate);

            Issue saved = issueDao.create(conn, issue);

            recordActivity(conn, saved.getId(), actor.getId(), ActivityAction.CREATED,
                    null, null, saved.getIssueCode(), "Reported " + validType.getDisplayName() + ": " + validTitle);

            if (resolvedAssignee != null) {
                IssueAssignment assignment = new IssueAssignment();
                assignment.setIssueId(saved.getId());
                assignment.setAssigneeId(resolvedAssignee.getId());
                assignment.setAssignedBy(actor.getId());
                assignment.setNotes("Initial assignment on issue creation");
                assignmentDao.create(conn, assignment);

                recordActivity(conn, saved.getId(), actor.getId(), ActivityAction.ASSIGNED,
                        "assignee", "Unassigned", resolvedAssignee.getFullName(),
                        "Assigned to " + resolvedAssignee.getFullName());
            }

            return saved.getId();
        });

        return issueDao.findById(createdId)
                .orElseThrow(() -> new EntityNotFoundException("Created issue could not be reloaded."));
    }

    public Issue updateIssue(
            User actor,
            long issueId,
            String title,
            String description,
            IssueType issueType,
            Severity severity,
            Priority priority,
            LocalDate dueDate) {
        authz.requireCanEditIssueDetails(actor);

        Issue existing = getIssueById(actor, issueId);
        String validTitle = InputValidator.requireNonBlank(title, "Issue title", 200);
        String validDesc = InputValidator.requireNonBlank(description, "Description", 5000);
        IssueType validType = InputValidator.requireNonNull(issueType, "Issue type");
        Severity validSeverity = InputValidator.requireNonNull(severity, "Severity");
        Priority validPriority = InputValidator.requireNonNull(priority, "Priority");

        connectionManager.executeInTransactionVoid(conn -> {
            Issue updated = new Issue();
            updated.setId(issueId);
            updated.setTitle(validTitle);
            updated.setDescription(validDesc);
            updated.setIssueType(validType);
            updated.setSeverity(validSeverity);
            updated.setPriority(validPriority);
            updated.setDueDate(dueDate);

            issueDao.update(conn, updated);

            logFieldChangeIfChanged(conn, issueId, actor.getId(), "title", existing.getTitle(), validTitle);
            logFieldChangeIfChanged(conn, issueId, actor.getId(), "issue_type",
                    existing.getIssueType().name(), validType.name());
            logFieldChangeIfChanged(conn, issueId, actor.getId(), "severity",
                    existing.getSeverity().name(), validSeverity.name());
            logFieldChangeIfChanged(conn, issueId, actor.getId(), "priority",
                    existing.getPriority().name(), validPriority.name());
            if (!Objects.equals(existing.getDueDate(), dueDate)) {
                logFieldChangeIfChanged(conn, issueId, actor.getId(), "due_date",
                        existing.getDueDate() != null ? existing.getDueDate().toString() : "None",
                        dueDate != null ? dueDate.toString() : "None");
            }
        });

        return getIssueById(actor, issueId);
    }

    public Issue assignIssue(User actor, long issueId, long assigneeUserId, String notes) {
        authz.requireAdmin(actor);
        Issue existing = getIssueById(actor, issueId);
        User newAssignee = validateDeveloperAssignee(assigneeUserId);

        if (Objects.equals(existing.getAssigneeId(), assigneeUserId)) {
            throw new ValidationException("Issue is already assigned to " + newAssignee.getFullName() + ".");
        }

        boolean isReassignment = existing.getAssigneeId() != null;
        String oldName = existing.getAssigneeName() != null ? existing.getAssigneeName() : "Unassigned";
        String cleanNotes = notes != null ? notes.trim() : "";

        connectionManager.executeInTransactionVoid(conn -> {
            assignmentDao.closeActiveAssignments(conn, issueId);

            IssueAssignment assignment = new IssueAssignment();
            assignment.setIssueId(issueId);
            assignment.setAssigneeId(newAssignee.getId());
            assignment.setAssignedBy(actor.getId());
            assignment.setNotes(cleanNotes);
            assignmentDao.create(conn, assignment);

            issueDao.updateAssignee(conn, issueId, newAssignee.getId());

            recordActivity(
                    conn,
                    issueId,
                    actor.getId(),
                    isReassignment ? ActivityAction.REASSIGNED : ActivityAction.ASSIGNED,
                    "assignee",
                    oldName,
                    newAssignee.getFullName(),
                    cleanNotes.isBlank()
                            ? (isReassignment ? "Reassigned to " : "Assigned to ") + newAssignee.getFullName()
                            : cleanNotes
            );
        });

        return getIssueById(actor, issueId);
    }

    public Issue transitionStatus(User actor, long issueId, IssueStatus targetStatus, String noteOrResolution) {
        InputValidator.requireNonNull(targetStatus, "Target status");
        Issue existing = getIssueById(actor, issueId);
        authz.requireCanTransitionStatus(actor, existing, targetStatus);

        IssueStatus currentStatus = existing.getStatus();
        if (currentStatus == targetStatus) {
            throw new InvalidTransitionException("Issue is already in status " + targetStatus.getDisplayName() + ".");
        }

        Set<IssueStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(currentStatus, Set.of());
        if (!allowed.contains(targetStatus)) {
            throw new InvalidTransitionException(
                    "Invalid status transition from " + currentStatus.getDisplayName()
                    + " to " + targetStatus.getDisplayName() + "."
            );
        }

        String resolutionNotes = existing.getResolutionNotes();
        LocalDateTime resolvedAt = existing.getResolvedAt();
        LocalDateTime closedAt = existing.getClosedAt();
        String details;
        ActivityAction actionType;

        if (targetStatus == IssueStatus.RESOLVED) {
            resolutionNotes = InputValidator.requireNonBlank(noteOrResolution, "Resolution details", 4000);
            resolvedAt = LocalDateTime.now();
            closedAt = null;
            actionType = ActivityAction.RESOLVED;
            details = "Marked resolved: " + resolutionNotes;
        } else if (targetStatus == IssueStatus.CLOSED) {
            if (resolvedAt == null) {
                resolvedAt = LocalDateTime.now();
            }
            closedAt = LocalDateTime.now();
            actionType = ActivityAction.CLOSED;
            details = (noteOrResolution != null && !noteOrResolution.isBlank())
                    ? "Verified & closed: " + noteOrResolution.trim()
                    : "Verified and closed";
        } else if (targetStatus == IssueStatus.REOPENED) {
            String reason = InputValidator.requireNonBlank(noteOrResolution, "Reopen reason", 500);
            resolvedAt = null;
            closedAt = null;
            actionType = ActivityAction.REOPENED;
            details = "Reopened: " + reason;
        } else {
            actionType = ActivityAction.STATUS_CHANGED;
            details = "Status changed from " + currentStatus.getDisplayName() + " to " + targetStatus.getDisplayName();
        }

        final String finalResolutionNotes = resolutionNotes;
        final LocalDateTime finalResolvedAt = resolvedAt;
        final LocalDateTime finalClosedAt = closedAt;
        final ActivityAction finalAction = actionType;
        final String finalDetails = details;

        connectionManager.executeInTransactionVoid(conn -> {
            issueDao.updateStatus(conn, issueId, targetStatus, finalResolutionNotes, finalResolvedAt, finalClosedAt);
            recordActivity(conn, issueId, actor.getId(), finalAction, "status",
                    currentStatus.name(), targetStatus.name(), finalDetails);
        });

        return getIssueById(actor, issueId);
    }

    public void deleteIssue(User actor, long issueId) {
        authz.requireAdmin(actor);
        getIssueById(actor, issueId);
        issueDao.deleteById(issueId);
    }

    public Issue getIssueById(User actor, long issueId) {
        authz.requireAuthenticated(actor);
        return issueDao.findById(issueId)
                .orElseThrow(() -> new EntityNotFoundException("Issue not found (ID: " + issueId + ")."));
    }

    public List<Issue> searchIssues(User actor, IssueFilter filter) {
        authz.requireAuthenticated(actor);
        return issueDao.findAll(filter);
    }

    public List<IssueActivity> getActivityHistory(User actor, long issueId) {
        authz.requireAuthenticated(actor);
        return activityDao.findByIssueId(issueId);
    }

    public List<IssueAssignment> getAssignmentHistory(User actor, long issueId) {
        authz.requireAuthenticated(actor);
        return assignmentDao.findByIssueId(issueId);
    }

    private User validateDeveloperAssignee(long assigneeUserId) {
        User user = userDao.findById(assigneeUserId)
                .orElseThrow(() -> new EntityNotFoundException("Assignee user not found."));
        if (!user.isActive()) {
            throw new ValidationException("Cannot assign an issue to an inactive user.");
        }
        if (user.getRole() != Role.DEVELOPER) {
            throw new ValidationException("Issues can only be assigned to users with the Developer role.");
        }
        return user;
    }

    private void logFieldChangeIfChanged(
            Connection conn,
            long issueId,
            long actorId,
            String fieldName,
            String oldVal,
            String newVal) {
        if (!Objects.equals(oldVal, newVal)) {
            recordActivity(conn, issueId, actorId, ActivityAction.UPDATED, fieldName, oldVal, newVal,
                    "Updated " + fieldName + " from '" + oldVal + "' to '" + newVal + "'");
        }
    }

    private void recordActivity(
            Connection conn,
            long issueId,
            long actorId,
            ActivityAction action,
            String fieldName,
            String oldVal,
            String newVal,
            String details) {
        IssueActivity activity = new IssueActivity();
        activity.setIssueId(issueId);
        activity.setActorId(actorId);
        activity.setActionType(action);
        activity.setFieldName(fieldName);
        activity.setOldValue(oldVal);
        activity.setNewValue(newVal);
        activity.setDetails(details);
        activityDao.create(conn, activity);
    }
}
