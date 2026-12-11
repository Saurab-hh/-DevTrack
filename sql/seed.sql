-- =============================================================================
-- DevTrack - Optional Sample Seed Data for Local Testing / Portfolio Demo
-- Run after sql/schema.sql:
--   SOURCE sql/seed.sql;
--
-- Demo account password for all seeded users below: DevTrack@2026
-- (Hashed with BCrypt work factor 12 via com.devtrack.util.PasswordHasher)
-- =============================================================================

USE devtrack;

INSERT INTO users (username, email, full_name, password_hash, role, is_active) VALUES
('admin',   'admin@devtrack.local',   'Aarav Sharma (PM)',   '$2a$12$ARqOqOewMCYqtx/JpEuDD.XRu4jcKebrvSeb/kz3YNls6pSLUoQym', 'ADMIN',     TRUE),
('dev_ria', 'ria@devtrack.local',     'Ria Verma',           '$2a$12$ARqOqOewMCYqtx/JpEuDD.XRu4jcKebrvSeb/kz3YNls6pSLUoQym', 'DEVELOPER', TRUE),
('dev_kabir','kabir@devtrack.local',  'Kabir Patel',         '$2a$12$ARqOqOewMCYqtx/JpEuDD.XRu4jcKebrvSeb/kz3YNls6pSLUoQym', 'DEVELOPER', TRUE),
('qa_meera','meera@devtrack.local',   'Meera Nair',          '$2a$12$ARqOqOewMCYqtx/JpEuDD.XRu4jcKebrvSeb/kz3YNls6pSLUoQym', 'TESTER',    TRUE);

INSERT INTO projects (project_key, name, description, status, start_date, target_end_date, created_by)
SELECT 'CORE', 'DevTrack Core Engine', 'Backend services, JDBC persistence, and RBAC module.', 'ACTIVE',
       DATE_SUB(CURDATE(), INTERVAL 30 DAY), DATE_ADD(CURDATE(), INTERVAL 45 DAY), id
FROM users WHERE username = 'admin';

INSERT INTO projects (project_key, name, description, status, start_date, target_end_date, created_by)
SELECT 'PORTAL', 'Analytics & Reporting UI', 'Desktop analytics dashboard, charts, and issue filters.', 'ACTIVE',
       DATE_SUB(CURDATE(), INTERVAL 20 DAY), DATE_ADD(CURDATE(), INTERVAL 60 DAY), id
FROM users WHERE username = 'admin';

INSERT INTO project_members (project_id, user_id, project_role)
SELECT p.id, u.id,
       CASE u.role WHEN 'ADMIN' THEN 'MANAGER' WHEN 'DEVELOPER' THEN 'DEVELOPER' ELSE 'TESTER' END
FROM projects p
CROSS JOIN users u;

INSERT INTO issues (
    issue_code, project_id, title, description, issue_type, severity, priority, status,
    reporter_id, assignee_id, resolution_notes, due_date, created_at, resolved_at
)
VALUES
(
    'CORE-1',
    (SELECT id FROM projects WHERE project_key = 'CORE'),
    'Login fails when username has trailing space',
    'Users pasting usernames with trailing spaces receive invalid credentials instead of trimmed lookup.',
    'BUG', 'HIGH', 'HIGH', 'RESOLVED',
    (SELECT id FROM users WHERE username = 'qa_meera'),
    (SELECT id FROM users WHERE username = 'dev_ria'),
    'Trimmed username in InputValidator before DAO lookup.',
    DATE_ADD(CURDATE(), INTERVAL 5 DAY),
    DATE_SUB(NOW(), INTERVAL 6 DAY),
    DATE_SUB(NOW(), INTERVAL 2 DAY)
),
(
    'CORE-2',
    (SELECT id FROM projects WHERE project_key = 'CORE'),
    'Transaction rollback missing on reassignment error',
    'If activity logging throws an exception, partial assignee update must roll back atomically.',
    'BUG', 'CRITICAL', 'URGENT', 'IN_PROGRESS',
    (SELECT id FROM users WHERE username = 'qa_meera'),
    (SELECT id FROM users WHERE username = 'dev_kabir'),
    NULL,
    DATE_SUB(CURDATE(), INTERVAL 1 DAY),
    DATE_SUB(NOW(), INTERVAL 15 DAY),
    NULL
),
(
    'PORTAL-1',
    (SELECT id FROM projects WHERE project_key = 'PORTAL'),
    'Add developer workload bar chart to dashboard',
    'Display active vs resolved issues per developer on the analytics panel.',
    'FEATURE', 'MEDIUM', 'MEDIUM', 'CLOSED',
    (SELECT id FROM users WHERE username = 'admin'),
    (SELECT id FROM users WHERE username = 'dev_ria'),
    'Implemented JFreeChart bar chart inside DashboardPanel.',
    DATE_SUB(CURDATE(), INTERVAL 2 DAY),
    DATE_SUB(NOW(), INTERVAL 10 DAY),
    DATE_SUB(NOW(), INTERVAL 4 DAY)
),
(
    'PORTAL-2',
    (SELECT id FROM projects WHERE project_key = 'PORTAL'),
    'Critical PDF/CSV export button responsiveness',
    'Dashboard export action stalls UI thread on large result sets.',
    'BUG', 'CRITICAL', 'HIGH', 'OPEN',
    (SELECT id FROM users WHERE username = 'qa_meera'),
    (SELECT id FROM users WHERE username = 'dev_ria'),
    NULL,
    DATE_ADD(CURDATE(), INTERVAL 1 DAY),
    DATE_SUB(NOW(), INTERVAL 8 DAY),
    NULL
);

INSERT INTO issue_assignments (issue_id, assignee_id, assigned_by, notes)
SELECT i.id, i.assignee_id, (SELECT id FROM users WHERE username = 'admin'), 'Seeded assignment'
FROM issues i
WHERE i.assignee_id IS NOT NULL;

INSERT INTO issue_activity (issue_id, actor_id, action_type, field_name, old_value, new_value, details)
SELECT i.id, i.reporter_id, 'CREATED', NULL, NULL, i.issue_code, CONCAT('Reported ', i.title)
FROM issues i;

INSERT INTO comments (issue_id, author_id, body)
SELECT (SELECT id FROM issues WHERE issue_code = 'CORE-2'),
       (SELECT id FROM users WHERE username = 'dev_kabir'),
       'Investigating ConnectionManager rollback path and adding integration verification.';
