package com.devtrack.dao;

import com.devtrack.model.IssueActivity;

import java.sql.Connection;
import java.util.List;

/**
 * Data access operations for chronological issue audit history.
 */
public interface IssueActivityDao {

    IssueActivity create(Connection conn, IssueActivity activity);

    List<IssueActivity> findByIssueId(long issueId);
}
