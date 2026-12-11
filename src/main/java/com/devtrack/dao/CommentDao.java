package com.devtrack.dao;

import com.devtrack.model.Comment;

import java.sql.Connection;
import java.util.List;

/**
 * Data access operations for issue comments.
 */
public interface CommentDao {

    Comment create(Connection conn, Comment comment);

    List<Comment> findByIssueId(long issueId);
}
