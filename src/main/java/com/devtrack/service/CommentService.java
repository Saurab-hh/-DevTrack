package com.devtrack.service;

import com.devtrack.config.ConnectionManager;
import com.devtrack.dao.CommentDao;
import com.devtrack.dao.IssueActivityDao;
import com.devtrack.dao.IssueDao;
import com.devtrack.exception.EntityNotFoundException;
import com.devtrack.model.Comment;
import com.devtrack.model.IssueActivity;
import com.devtrack.model.User;
import com.devtrack.model.enums.ActivityAction;
import com.devtrack.util.InputValidator;

import java.util.List;

/**
 * Manages issue discussion comments and logs comment activity transactionally.
 */
public class CommentService {

    private final ConnectionManager connectionManager;
    private final CommentDao commentDao;
    private final IssueDao issueDao;
    private final IssueActivityDao activityDao;
    private final AuthorizationService authz;

    public CommentService(
            ConnectionManager connectionManager,
            CommentDao commentDao,
            IssueDao issueDao,
            IssueActivityDao activityDao,
            AuthorizationService authz) {
        this.connectionManager = connectionManager;
        this.commentDao = commentDao;
        this.issueDao = issueDao;
        this.activityDao = activityDao;
        this.authz = authz;
    }

    public Comment addComment(User actor, long issueId, String body) {
        authz.requireAuthenticated(actor);
        String validBody = InputValidator.requireNonBlank(body, "Comment", 2000);

        issueDao.findById(issueId)
                .orElseThrow(() -> new EntityNotFoundException("Issue not found."));

        return connectionManager.executeInTransaction(conn -> {
            Comment comment = new Comment();
            comment.setIssueId(issueId);
            comment.setAuthorId(actor.getId());
            comment.setBody(validBody);
            Comment saved = commentDao.create(conn, comment);
            saved.setAuthorName(actor.getFullName());
            saved.setAuthorRole(actor.getRole());

            IssueActivity activity = new IssueActivity();
            activity.setIssueId(issueId);
            activity.setActorId(actor.getId());
            activity.setActionType(ActivityAction.COMMENT_ADDED);
            activity.setFieldName("comment");
            activity.setDetails("Commented: " + (validBody.length() > 80 ? validBody.substring(0, 77) + "..." : validBody));
            activityDao.create(conn, activity);

            return saved;
        });
    }

    public List<Comment> getCommentsForIssue(User actor, long issueId) {
        authz.requireAuthenticated(actor);
        return commentDao.findByIssueId(issueId);
    }
}
