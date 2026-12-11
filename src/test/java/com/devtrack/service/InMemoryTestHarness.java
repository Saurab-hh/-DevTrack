package com.devtrack.service;

import com.devtrack.config.ConnectionManager;
import com.devtrack.config.DatabaseConfig;
import com.devtrack.dao.*;
import com.devtrack.model.*;
import com.devtrack.model.dto.IssueFilter;
import com.devtrack.model.enums.IssueStatus;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory test fixture implementing DAO interfaces and transactional ConnectionManager
 * so service-layer business rules, RBAC, and transactions can be unit-tested without MySQL.
 */
final class InMemoryTestHarness {

    final ConnectionManager connectionManager;
    final InMemoryUserDao userDao = new InMemoryUserDao();
    final InMemoryProjectDao projectDao = new InMemoryProjectDao();
    final InMemoryProjectMemberDao memberDao = new InMemoryProjectMemberDao();
    final InMemoryIssueDao issueDao = new InMemoryIssueDao();
    final InMemoryCommentDao commentDao = new InMemoryCommentDao();
    final InMemoryActivityDao activityDao = new InMemoryActivityDao();
    final InMemoryAssignmentDao assignmentDao = new InMemoryAssignmentDao();

    final AuthorizationService authz = new AuthorizationService();
    final AuthService authService = new AuthService(userDao);
    final UserService userService = new UserService(userDao, authz);
    final ProjectService projectService;
    final IssueService issueService;
    final CommentService commentService;

    InMemoryTestHarness() {
        Connection dummyConn = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    if ("getAutoCommit".equals(method.getName())) return true;
                    if ("isValid".equals(method.getName())) return true;
                    return null;
                });

        this.connectionManager = new ConnectionManager(new DatabaseConfig("jdbc:test", "u", "p")) {
            @Override
            public Connection getConnection() {
                return dummyConn;
            }
        };

        this.projectService = new ProjectService(connectionManager, projectDao, memberDao, userDao, authz);
        this.issueService = new IssueService(
                connectionManager, issueDao, projectDao, userDao, activityDao, assignmentDao, authz);
        this.commentService = new CommentService(
                connectionManager, commentDao, issueDao, activityDao, authz);
    }

    static class InMemoryUserDao implements UserDao {
        private final AtomicLong seq = new AtomicLong(1);
        private final Map<Long, User> store = new LinkedHashMap<>();

        @Override
        public User create(User user) {
            user.setId(seq.getAndIncrement());
            user.setCreatedAt(LocalDateTime.now());
            store.put(user.getId(), user);
            return user;
        }

        @Override
        public Optional<User> findById(long id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public Optional<User> findByUsername(String username) {
            return store.values().stream().filter(u -> u.getUsername().equals(username)).findFirst();
        }

        @Override
        public Optional<User> findByEmail(String email) {
            return store.values().stream().filter(u -> u.getEmail().equalsIgnoreCase(email)).findFirst();
        }

        @Override
        public List<User> findAll() {
            return new ArrayList<>(store.values());
        }

        @Override
        public List<User> findActiveByRole(com.devtrack.model.enums.Role role) {
            return store.values().stream().filter(u -> u.isActive() && u.getRole() == role).toList();
        }

        @Override
        public boolean update(User user) {
            store.put(user.getId(), user);
            return true;
        }

        @Override
        public boolean updateActiveStatus(long userId, boolean active) {
            User u = store.get(userId);
            if (u == null) return false;
            u.setActive(active);
            return true;
        }

        @Override
        public long countUsers() {
            return store.size();
        }
    }

    static class InMemoryProjectDao implements ProjectDao {
        private final AtomicLong seq = new AtomicLong(1);
        private final Map<Long, Project> store = new LinkedHashMap<>();

        @Override
        public Project create(Project project) {
            return create(null, project);
        }

        @Override
        public Project create(Connection conn, Project project) {
            project.setId(seq.getAndIncrement());
            project.setCreatedAt(LocalDateTime.now());
            store.put(project.getId(), project);
            return project;
        }

        @Override
        public Optional<Project> findById(long id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public Optional<Project> findByKey(String projectKey) {
            return store.values().stream().filter(p -> p.getProjectKey().equals(projectKey)).findFirst();
        }

        @Override
        public List<Project> findAll() {
            return new ArrayList<>(store.values());
        }

        @Override
        public List<Project> findByMemberUserId(long userId) {
            return new ArrayList<>(store.values());
        }

        @Override
        public boolean update(Project project) {
            store.put(project.getId(), project);
            return true;
        }

        @Override
        public boolean deleteById(long id) {
            return store.remove(id) != null;
        }
    }

    static class InMemoryProjectMemberDao implements ProjectMemberDao {
        private final AtomicLong seq = new AtomicLong(1);
        private final List<ProjectMember> members = new ArrayList<>();

        @Override
        public ProjectMember addMember(ProjectMember member) {
            return addMember(null, member);
        }

        @Override
        public ProjectMember addMember(Connection conn, ProjectMember member) {
            member.setId(seq.getAndIncrement());
            member.setJoinedAt(LocalDateTime.now());
            members.add(member);
            return member;
        }

        @Override
        public boolean removeMember(long projectId, long userId) {
            return members.removeIf(m -> m.getProjectId() == projectId && m.getUserId() == userId);
        }

        @Override
        public boolean isMember(long projectId, long userId) {
            return members.stream().anyMatch(m -> m.getProjectId() == projectId && m.getUserId() == userId);
        }

        @Override
        public List<ProjectMember> findByProjectId(long projectId) {
            return members.stream().filter(m -> m.getProjectId() == projectId).toList();
        }
    }

    class InMemoryIssueDao implements IssueDao {
        private final AtomicLong seq = new AtomicLong(1);
        private final Map<Long, Issue> store = new LinkedHashMap<>();

        @Override
        public Issue create(Connection conn, Issue issue) {
            issue.setId(seq.getAndIncrement());
            issue.setCreatedAt(LocalDateTime.now());
            issue.setUpdatedAt(LocalDateTime.now());
            hydrateNames(issue);
            store.put(issue.getId(), issue);
            return issue;
        }

        @Override
        public Optional<Issue> findById(long id) {
            Issue i = store.get(id);
            if (i != null) hydrateNames(i);
            return Optional.ofNullable(i);
        }

        @Override
        public Optional<Issue> findByCode(String issueCode) {
            return store.values().stream().filter(i -> i.getIssueCode().equals(issueCode)).findFirst();
        }

        @Override
        public List<Issue> findAll(IssueFilter filter) {
            return store.values().stream().filter(i -> {
                if (filter == null) return true;
                if (filter.getStatus() != null && i.getStatus() != filter.getStatus()) return false;
                if (filter.getPriority() != null && i.getPriority() != filter.getPriority()) return false;
                if (filter.getSeverity() != null && i.getSeverity() != filter.getSeverity()) return false;
                if (filter.getAssigneeId() != null && !Objects.equals(i.getAssigneeId(), filter.getAssigneeId())) return false;
                if (filter.getSearchQuery() != null && !filter.getSearchQuery().isBlank()) {
                    String q = filter.getSearchQuery().toLowerCase();
                    return i.getTitle().toLowerCase().contains(q) || i.getIssueCode().toLowerCase().contains(q);
                }
                return true;
            }).toList();
        }

        @Override
        public List<Issue> findByAssigneeId(long assigneeId) {
            return store.values().stream().filter(i -> Objects.equals(i.getAssigneeId(), assigneeId)).toList();
        }

        @Override
        public int nextSequenceNumberForProject(Connection conn, long projectId) {
            return (int) store.values().stream().filter(i -> i.getProjectId() == projectId).count() + 1;
        }

        @Override
        public boolean update(Connection conn, Issue issue) {
            Issue existing = store.get(issue.getId());
            if (existing == null) return false;
            existing.setTitle(issue.getTitle());
            existing.setDescription(issue.getDescription());
            existing.setIssueType(issue.getIssueType());
            existing.setSeverity(issue.getSeverity());
            existing.setPriority(issue.getPriority());
            existing.setDueDate(issue.getDueDate());
            return true;
        }

        @Override
        public boolean updateAssignee(Connection conn, long issueId, Long assigneeId) {
            Issue existing = store.get(issueId);
            if (existing == null) return false;
            existing.setAssigneeId(assigneeId);
            hydrateNames(existing);
            return true;
        }

        @Override
        public boolean updateStatus(Connection conn, long issueId, IssueStatus status,
                                    String resolutionNotes, LocalDateTime resolvedAt, LocalDateTime closedAt) {
            Issue existing = store.get(issueId);
            if (existing == null) return false;
            existing.setStatus(status);
            existing.setResolutionNotes(resolutionNotes);
            existing.setResolvedAt(resolvedAt);
            existing.setClosedAt(closedAt);
            return true;
        }

        @Override
        public boolean deleteById(long id) {
            return store.remove(id) != null;
        }

        private void hydrateNames(Issue i) {
            projectDao.findById(i.getProjectId()).ifPresent(p -> {
                i.setProjectKey(p.getProjectKey());
                i.setProjectName(p.getName());
            });
            userDao.findById(i.getReporterId()).ifPresent(u -> i.setReporterName(u.getFullName()));
            if (i.getAssigneeId() != null) {
                userDao.findById(i.getAssigneeId()).ifPresent(u -> i.setAssigneeName(u.getFullName()));
            } else {
                i.setAssigneeName(null);
            }
        }
    }

    static class InMemoryCommentDao implements CommentDao {
        private final AtomicLong seq = new AtomicLong(1);
        private final List<Comment> list = new ArrayList<>();

        @Override
        public Comment create(Connection conn, Comment comment) {
            comment.setId(seq.getAndIncrement());
            comment.setCreatedAt(LocalDateTime.now());
            list.add(comment);
            return comment;
        }

        @Override
        public List<Comment> findByIssueId(long issueId) {
            return list.stream().filter(c -> c.getIssueId() == issueId).toList();
        }
    }

    static class InMemoryActivityDao implements IssueActivityDao {
        private final AtomicLong seq = new AtomicLong(1);
        private final List<IssueActivity> list = new ArrayList<>();

        @Override
        public IssueActivity create(Connection conn, IssueActivity activity) {
            activity.setId(seq.getAndIncrement());
            activity.setCreatedAt(LocalDateTime.now());
            list.add(activity);
            return activity;
        }

        @Override
        public List<IssueActivity> findByIssueId(long issueId) {
            return list.stream().filter(a -> a.getIssueId() == issueId).toList();
        }
    }

    static class InMemoryAssignmentDao implements IssueAssignmentDao {
        private final AtomicLong seq = new AtomicLong(1);
        private final List<IssueAssignment> list = new ArrayList<>();

        @Override
        public void closeActiveAssignments(Connection conn, long issueId) {
            list.stream()
                .filter(a -> a.getIssueId() == issueId && a.getUnassignedAt() == null)
                .forEach(a -> a.setUnassignedAt(LocalDateTime.now()));
        }

        @Override
        public IssueAssignment create(Connection conn, IssueAssignment assignment) {
            assignment.setId(seq.getAndIncrement());
            assignment.setAssignedAt(LocalDateTime.now());
            list.add(assignment);
            return assignment;
        }

        @Override
        public List<IssueAssignment> findByIssueId(long issueId) {
            return list.stream().filter(a -> a.getIssueId() == issueId).toList();
        }
    }
}
