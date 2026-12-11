package com.devtrack.dao;

import com.devtrack.model.ProjectMember;

import java.sql.Connection;
import java.util.List;

/**
 * Data access operations for project team memberships.
 */
public interface ProjectMemberDao {

    ProjectMember addMember(ProjectMember member);

    ProjectMember addMember(Connection conn, ProjectMember member);

    boolean removeMember(long projectId, long userId);

    boolean isMember(long projectId, long userId);

    List<ProjectMember> findByProjectId(long projectId);
}
