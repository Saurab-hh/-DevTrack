package com.devtrack.dao;

import com.devtrack.model.IssueAssignment;

import java.sql.Connection;
import java.util.List;

/**
 * Data access operations for issue assignment history.
 */
public interface IssueAssignmentDao {

    void closeActiveAssignments(Connection conn, long issueId);

    IssueAssignment create(Connection conn, IssueAssignment assignment);

    List<IssueAssignment> findByIssueId(long issueId);
}
