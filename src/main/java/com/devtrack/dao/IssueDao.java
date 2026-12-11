package com.devtrack.dao;

import com.devtrack.model.Issue;
import com.devtrack.model.dto.IssueFilter;
import com.devtrack.model.enums.IssueStatus;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Data access operations for tracked issues.
 */
public interface IssueDao {

    Issue create(Connection conn, Issue issue);

    Optional<Issue> findById(long id);

    Optional<Issue> findByCode(String issueCode);

    List<Issue> findAll(IssueFilter filter);

    List<Issue> findByAssigneeId(long assigneeId);

    int nextSequenceNumberForProject(Connection conn, long projectId);

    boolean update(Connection conn, Issue issue);

    boolean updateAssignee(Connection conn, long issueId, Long assigneeId);

    boolean updateStatus(
            Connection conn,
            long issueId,
            IssueStatus status,
            String resolutionNotes,
            LocalDateTime resolvedAt,
            LocalDateTime closedAt
    );

    boolean deleteById(long id);
}
