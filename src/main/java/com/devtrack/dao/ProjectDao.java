package com.devtrack.dao;

import com.devtrack.model.Project;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

/**
 * Data access operations for software projects.
 */
public interface ProjectDao {

    Project create(Project project);

    Project create(Connection conn, Project project);

    Optional<Project> findById(long id);

    Optional<Project> findByKey(String projectKey);

    List<Project> findAll();

    List<Project> findByMemberUserId(long userId);

    boolean update(Project project);

    boolean deleteById(long id);
}
