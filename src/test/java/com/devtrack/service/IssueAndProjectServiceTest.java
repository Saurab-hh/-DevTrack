package com.devtrack.service;

import com.devtrack.exception.AuthorizationException;
import com.devtrack.exception.InvalidTransitionException;
import com.devtrack.exception.ValidationException;
import com.devtrack.model.Issue;
import com.devtrack.model.IssueActivity;
import com.devtrack.model.IssueAssignment;
import com.devtrack.model.Project;
import com.devtrack.model.User;
import com.devtrack.model.dto.IssueFilter;
import com.devtrack.model.enums.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IssueAndProjectServiceTest {

    private InMemoryTestHarness harness;
    private User admin;
    private User dev1;
    private User dev2;
    private User tester;
    private Project project;

    @BeforeEach
    void setUp() {
        harness = new InMemoryTestHarness();
        admin = harness.userService.createUser(null, "admin", "admin@devtrack.io", "PM Admin", "Pass1234!", Role.ADMIN);
        dev1 = harness.userService.createUser(admin, "dev1", "dev1@devtrack.io", "Alice Dev", "Pass1234!", Role.DEVELOPER);
        dev2 = harness.userService.createUser(admin, "dev2", "dev2@devtrack.io", "Bob Dev", "Pass1234!", Role.DEVELOPER);
        tester = harness.userService.createUser(admin, "qa1", "qa1@devtrack.io", "Cara QA", "Pass1234!", Role.TESTER);

        project = harness.projectService.createProject(
                admin, "DEV", "DevTrack Core", "Main tracker", ProjectStatus.ACTIVE,
                LocalDate.now(), LocalDate.now().plusMonths(1));
    }

    @Test
    void createAssignReassignAndCommentRecordsFullHistory() {
        Issue bug = harness.issueService.createIssue(
                tester, project.getId(), "NullPointer on login", "Stack trace on empty token",
                IssueType.BUG, Severity.CRITICAL, Priority.URGENT, null, LocalDate.now().plusDays(2));

        assertEquals("DEV-1", bug.getIssueCode());
        assertEquals(IssueStatus.OPEN, bug.getStatus());

        // Developer cannot assign issues
        assertThrows(AuthorizationException.class,
                () -> harness.issueService.assignIssue(dev1, bug.getId(), dev1.getId(), "Self assign"));

        // Admin assigns to dev1, then reassigns to dev2
        harness.issueService.assignIssue(admin, bug.getId(), dev1.getId(), "Initial triage");
        Issue reassigned = harness.issueService.assignIssue(admin, bug.getId(), dev2.getId(), "Load balancing");
        assertEquals(dev2.getId(), reassigned.getAssigneeId());

        List<IssueAssignment> assignments = harness.issueService.getAssignmentHistory(admin, bug.getId());
        assertEquals(2, assignments.size());
        assertNotNull(assignments.get(0).getUnassignedAt());
        assertNull(assignments.get(1).getUnassignedAt());

        harness.commentService.addComment(dev2, bug.getId(), "Reproduced locally, patching now.");
        assertEquals(1, harness.commentService.getCommentsForIssue(tester, bug.getId()).size());

        List<IssueActivity> history = harness.issueService.getActivityHistory(admin, bug.getId());
        assertTrue(history.stream().anyMatch(a -> a.getActionType() == ActivityAction.CREATED));
        assertTrue(history.stream().anyMatch(a -> a.getActionType() == ActivityAction.ASSIGNED));
        assertTrue(history.stream().anyMatch(a -> a.getActionType() == ActivityAction.REASSIGNED));
        assertTrue(history.stream().anyMatch(a -> a.getActionType() == ActivityAction.COMMENT_ADDED));
    }

    @Test
    void statusTransitionsEnforceWorkflowRbacAndResolutionNotes() {
        Issue bug = harness.issueService.createIssue(
                admin, project.getId(), "Chart axis overlap", "Long labels clip",
                IssueType.BUG, Severity.HIGH, Priority.HIGH, dev1.getId(), LocalDate.now().plusDays(3));

        // Unassigned developer cannot progress another developer's issue
        assertThrows(AuthorizationException.class,
                () -> harness.issueService.transitionStatus(dev2, bug.getId(), IssueStatus.IN_PROGRESS, null));

        // Cannot jump straight from OPEN to CLOSED
        assertThrows(InvalidTransitionException.class,
                () -> harness.issueService.transitionStatus(admin, bug.getId(), IssueStatus.CLOSED, null));

        // Assigned developer starts work
        Issue inProgress = harness.issueService.transitionStatus(dev1, bug.getId(), IssueStatus.IN_PROGRESS, null);
        assertEquals(IssueStatus.IN_PROGRESS, inProgress.getStatus());

        // Resolving requires resolution notes
        assertThrows(ValidationException.class,
                () -> harness.issueService.transitionStatus(dev1, bug.getId(), IssueStatus.RESOLVED, "   "));

        Issue resolved = harness.issueService.transitionStatus(
                dev1, bug.getId(), IssueStatus.RESOLVED, "Added label rotation to BarChart.");
        assertEquals(IssueStatus.RESOLVED, resolved.getStatus());
        assertNotNull(resolved.getResolvedAt());

        // Tester reopens unresolved fix, then verifies after second fix
        Issue reopened = harness.issueService.transitionStatus(
                tester, bug.getId(), IssueStatus.REOPENED, "Still clips at 1024px width");
        assertEquals(IssueStatus.REOPENED, reopened.getStatus());
        assertNull(reopened.getResolvedAt());

        harness.issueService.transitionStatus(dev1, bug.getId(), IssueStatus.RESOLVED, "Set dynamic tick margin");
        Issue closed = harness.issueService.transitionStatus(tester, bug.getId(), IssueStatus.CLOSED, "Verified on QA");
        assertEquals(IssueStatus.CLOSED, closed.getStatus());
        assertNotNull(closed.getClosedAt());
    }

    @Test
    void filterSearchAndProjectMemberManagementWorkCorrectly() {
        harness.projectService.addMember(admin, project.getId(), dev1.getId(), ProjectRole.DEVELOPER);
        assertEquals(2, harness.projectService.getProjectMembers(admin, project.getId()).size()); // creator + dev1

        harness.issueService.createIssue(
                tester, project.getId(), "Login timeout", "Session drops",
                IssueType.BUG, Severity.HIGH, Priority.URGENT, null, null);
        harness.issueService.createIssue(
                admin, project.getId(), "Export CSV", "Add report export",
                IssueType.FEATURE, Severity.LOW, Priority.LOW, dev1.getId(), null);

        IssueFilter filter = new IssueFilter();
        filter.setSearchQuery("timeout");
        List<Issue> found = harness.issueService.searchIssues(dev1, filter);
        assertEquals(1, found.size());
        assertEquals("Login timeout", found.get(0).getTitle());

        // Only Admin can delete issues
        assertThrows(AuthorizationException.class,
                () -> harness.issueService.deleteIssue(tester, found.get(0).getId()));
    }
}
