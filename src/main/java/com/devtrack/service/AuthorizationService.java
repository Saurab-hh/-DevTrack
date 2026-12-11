package com.devtrack.service;

import com.devtrack.exception.AuthenticationException;
import com.devtrack.exception.AuthorizationException;
import com.devtrack.model.Issue;
import com.devtrack.model.User;
import com.devtrack.model.enums.IssueStatus;
import com.devtrack.model.enums.Role;

/**
 * Centralizes role-based access control (RBAC) policies across all services.
 */
public class AuthorizationService {

    public void requireAuthenticated(User actor) {
        if (actor == null) {
            throw new AuthenticationException("You must be logged in to perform this action.");
        }
        if (!actor.isActive()) {
            throw new AuthorizationException("Your account is deactivated.");
        }
    }

    public void requireAdmin(User actor) {
        requireAuthenticated(actor);
        if (actor.getRole() != Role.ADMIN) {
            throw new AuthorizationException("Only Admin / Project Managers can perform this action.");
        }
    }

    public void requireCanCreateIssue(User actor) {
        requireAuthenticated(actor);
        if (actor.getRole() != Role.ADMIN && actor.getRole() != Role.TESTER) {
            throw new AuthorizationException("Only Admins or Testers can report new issues.");
        }
    }

    public void requireCanEditIssueDetails(User actor) {
        requireAuthenticated(actor);
        if (actor.getRole() != Role.ADMIN && actor.getRole() != Role.TESTER) {
            throw new AuthorizationException("Only Admins or Testers can modify issue details, severity, or priority.");
        }
    }

    public void requireCanTransitionStatus(User actor, Issue issue, IssueStatus targetStatus) {
        requireAuthenticated(actor);
        Role role = actor.getRole();

        if (role == Role.ADMIN) {
            return;
        }

        if (targetStatus == IssueStatus.IN_PROGRESS || targetStatus == IssueStatus.RESOLVED) {
            if (role != Role.DEVELOPER) {
                throw new AuthorizationException("Only assigned Developers or Admins can work on or resolve issues.");
            }
            if (issue.getAssigneeId() == null || !issue.getAssigneeId().equals(actor.getId())) {
                throw new AuthorizationException("Developers can only update status on issues assigned to them.");
            }
            return;
        }

        if (targetStatus == IssueStatus.CLOSED || targetStatus == IssueStatus.REOPENED) {
            if (role != Role.TESTER) {
                throw new AuthorizationException("Only Testers or Admins can verify (close) or reopen issues.");
            }
            return;
        }

        throw new AuthorizationException("You do not have permission for this status transition.");
    }
}
