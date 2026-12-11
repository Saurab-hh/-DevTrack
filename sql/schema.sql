-- =============================================================================
-- DevTrack - Developer Bug and Issue Tracking System
-- MySQL 8 Normalized Database Schema (3NF)
-- =============================================================================

CREATE DATABASE IF NOT EXISTS devtrack
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE devtrack;

-- -----------------------------------------------------------------------------
-- 1. users
-- Stores application accounts with role-based access control and BCrypt hashes.
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL,
    email         VARCHAR(120) NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          ENUM('ADMIN', 'DEVELOPER', 'TESTER') NOT NULL,
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT uq_users_username UNIQUE (username),
    CONSTRAINT uq_users_email    UNIQUE (email),
    INDEX idx_users_role         (role),
    INDEX idx_users_active       (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 2. projects
-- Stores tracked software projects managed by Admins / Project Managers.
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS projects (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_key     VARCHAR(16)  NOT NULL,
    name            VARCHAR(120) NOT NULL,
    description     TEXT         NULL,
    status          ENUM('ACTIVE', 'ON_HOLD', 'COMPLETED', 'ARCHIVED') NOT NULL DEFAULT 'ACTIVE',
    start_date      DATE         NOT NULL,
    target_end_date DATE         NULL,
    created_by      BIGINT       NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT uq_projects_key        UNIQUE (project_key),
    CONSTRAINT uq_projects_name       UNIQUE (name),
    CONSTRAINT fk_projects_created_by FOREIGN KEY (created_by) REFERENCES users (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_projects_dates     CHECK (target_end_date IS NULL OR target_end_date >= start_date),
    INDEX idx_projects_status         (status),
    INDEX idx_projects_created_by     (created_by)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 3. project_members
-- Resolves the M:N relationship between projects and users.
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS project_members (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id   BIGINT NOT NULL,
    user_id      BIGINT NOT NULL,
    project_role ENUM('MANAGER', 'DEVELOPER', 'TESTER') NOT NULL,
    joined_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_project_member      UNIQUE (project_id, user_id),
    CONSTRAINT fk_pm_project          FOREIGN KEY (project_id) REFERENCES projects (id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_pm_user             FOREIGN KEY (user_id) REFERENCES users (id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX idx_pm_project              (project_id),
    INDEX idx_pm_user                 (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 4. issues
-- Core entity for Bugs, Features, and Tasks with lifecycle timestamps.
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS issues (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    issue_code       VARCHAR(24)  NOT NULL,
    project_id       BIGINT       NOT NULL,
    title            VARCHAR(200) NOT NULL,
    description      TEXT         NOT NULL,
    issue_type       ENUM('BUG', 'FEATURE', 'TASK') NOT NULL,
    severity         ENUM('CRITICAL', 'HIGH', 'MEDIUM', 'LOW') NOT NULL,
    priority         ENUM('URGENT', 'HIGH', 'MEDIUM', 'LOW') NOT NULL,
    status           ENUM('OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED', 'REOPENED') NOT NULL DEFAULT 'OPEN',
    reporter_id      BIGINT       NOT NULL,
    assignee_id      BIGINT       NULL,
    resolution_notes TEXT         NULL,
    due_date         DATE         NULL,
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    resolved_at      TIMESTAMP    NULL,
    closed_at        TIMESTAMP    NULL,

    CONSTRAINT uq_issues_code          UNIQUE (issue_code),
    CONSTRAINT fk_issues_project       FOREIGN KEY (project_id) REFERENCES projects (id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_issues_reporter      FOREIGN KEY (reporter_id) REFERENCES users (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_issues_assignee      FOREIGN KEY (assignee_id) REFERENCES users (id)
        ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_issues_project_status    (project_id, status),
    INDEX idx_issues_assignee_status   (assignee_id, status),
    INDEX idx_issues_reporter          (reporter_id),
    INDEX idx_issues_severity_priority (severity, priority),
    INDEX idx_issues_due_date          (due_date),
    INDEX idx_issues_created_at        (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 5. comments
-- Collaboration thread attached to each issue.
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS comments (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    issue_id   BIGINT    NOT NULL,
    author_id  BIGINT    NOT NULL,
    body       TEXT      NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_comments_issue  FOREIGN KEY (issue_id) REFERENCES issues (id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_comments_author FOREIGN KEY (author_id) REFERENCES users (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_comments_issue_time (issue_id, created_at),
    INDEX idx_comments_author     (author_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 6. issue_activity
-- Chronological audit log of status transitions, edits, comments, assignments.
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS issue_activity (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    issue_id    BIGINT       NOT NULL,
    actor_id    BIGINT       NOT NULL,
    action_type ENUM(
        'CREATED',
        'UPDATED',
        'STATUS_CHANGED',
        'ASSIGNED',
        'REASSIGNED',
        'COMMENT_ADDED',
        'REOPENED',
        'RESOLVED',
        'CLOSED'
    ) NOT NULL,
    field_name  VARCHAR(64)  NULL,
    old_value   VARCHAR(255) NULL,
    new_value   VARCHAR(255) NULL,
    details     VARCHAR(500) NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_activity_issue  FOREIGN KEY (issue_id) REFERENCES issues (id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_activity_actor  FOREIGN KEY (actor_id) REFERENCES users (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_activity_issue_time (issue_id, created_at),
    INDEX idx_activity_actor      (actor_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 7. issue_assignments
-- Historical record of issue-to-developer assignments and reassignments.
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS issue_assignments (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    issue_id      BIGINT       NOT NULL,
    assignee_id   BIGINT       NOT NULL,
    assigned_by   BIGINT       NOT NULL,
    assigned_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    unassigned_at TIMESTAMP    NULL,
    notes         VARCHAR(255) NULL,

    CONSTRAINT fk_assign_issue       FOREIGN KEY (issue_id) REFERENCES issues (id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_assign_assignee    FOREIGN KEY (assignee_id) REFERENCES users (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_assign_assigned_by FOREIGN KEY (assigned_by) REFERENCES users (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_assign_issue_active    (issue_id, unassigned_at),
    INDEX idx_assign_assignee        (assignee_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
