# Database Schema – DevTrack (MySQL 8)

The relational schema in [sql/schema.sql](sql/schema.sql) is normalized to **Third Normal Form (3NF)** using `InnoDB` and `utf8mb4_unicode_ci`.

## Tables

### 1. `users`
| Column | Type | Constraints |
|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY AUTO_INCREMENT` |
| `username` | `VARCHAR(50)` | `NOT NULL UNIQUE (uq_users_username)` |
| `email` | `VARCHAR(120)` | `NOT NULL UNIQUE (uq_users_email)` |
| `full_name` | `VARCHAR(100)` | `NOT NULL` |
| `password_hash` | `VARCHAR(100)` | `NOT NULL` (BCrypt hash) |
| `role` | `ENUM('ADMIN','DEVELOPER','TESTER')` | `NOT NULL`, indexed (`idx_users_role`) |
| `is_active` | `BOOLEAN` | `NOT NULL DEFAULT TRUE`, indexed (`idx_users_active`) |
| `created_at` | `TIMESTAMP` | `NOT NULL DEFAULT CURRENT_TIMESTAMP` |
| `updated_at` | `TIMESTAMP` | `NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP` |

### 2. `projects`
| Column | Type | Constraints |
|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY AUTO_INCREMENT` |
| `project_key` | `VARCHAR(16)` | `NOT NULL UNIQUE (uq_projects_key)` |
| `name` | `VARCHAR(120)` | `NOT NULL UNIQUE (uq_projects_name)` |
| `description` | `TEXT` | `NULL` |
| `status` | `ENUM('ACTIVE','ON_HOLD','COMPLETED','ARCHIVED')` | `NOT NULL DEFAULT 'ACTIVE'` |
| `start_date` | `DATE` | `NOT NULL` |
| `target_end_date` | `DATE` | `NULL`, `CHECK (target_end_date IS NULL OR target_end_date >= start_date)` |
| `created_by` | `BIGINT` | `NOT NULL`, FK → `users(id)` (`ON DELETE RESTRICT`) |
| `created_at` / `updated_at` | `TIMESTAMP` | Automatic audit timestamps |

### 3. `project_members`
| Column | Type | Constraints |
|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY AUTO_INCREMENT` |
| `project_id` | `BIGINT` | `NOT NULL`, FK → `projects(id)` (`ON DELETE CASCADE`) |
| `user_id` | `BIGINT` | `NOT NULL`, FK → `users(id)` (`ON DELETE CASCADE`) |
| `project_role` | `ENUM('MANAGER','DEVELOPER','TESTER')` | `NOT NULL` |
| `joined_at` | `TIMESTAMP` | `NOT NULL DEFAULT CURRENT_TIMESTAMP` |
| Unique Constraint | — | `UNIQUE (project_id, user_id)` (`uq_project_member`) |

### 4. `issues`
| Column | Type | Constraints |
|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY AUTO_INCREMENT` |
| `issue_code` | `VARCHAR(24)` | `NOT NULL UNIQUE (uq_issues_code)` |
| `project_id` | `BIGINT` | `NOT NULL`, FK → `projects(id)` (`ON DELETE CASCADE`) |
| `title` | `VARCHAR(200)` | `NOT NULL` |
| `description` | `TEXT` | `NOT NULL` |
| `issue_type` | `ENUM('BUG','FEATURE','TASK')` | `NOT NULL` |
| `severity` | `ENUM('CRITICAL','HIGH','MEDIUM','LOW')` | `NOT NULL` |
| `priority` | `ENUM('URGENT','HIGH','MEDIUM','LOW')` | `NOT NULL` |
| `status` | `ENUM('OPEN','IN_PROGRESS','RESOLVED','CLOSED','REOPENED')` | `NOT NULL DEFAULT 'OPEN'` |
| `reporter_id` | `BIGINT` | `NOT NULL`, FK → `users(id)` (`ON DELETE RESTRICT`) |
| `assignee_id` | `BIGINT` | `NULL`, FK → `users(id)` (`ON DELETE SET NULL`) |
| `resolution_notes` | `TEXT` | `NULL` |
| `due_date` | `DATE` | `NULL` |
| `created_at` / `updated_at` | `TIMESTAMP` | Automatic audit timestamps |
| `resolved_at` / `closed_at` | `TIMESTAMP` | `NULL`, populated on lifecycle transitions |

Indexes: `(project_id, status)`, `(assignee_id, status)`, `(reporter_id)`, `(severity, priority)`, `(due_date)`, `(created_at)`.

### 5. `comments`
- `id` (PK), `issue_id` (FK → `issues(id)` `CASCADE`), `author_id` (FK → `users(id)` `RESTRICT`), `body` (`TEXT NOT NULL`), `created_at`, `updated_at`, index `(issue_id, created_at)`.

### 6. `issue_activity`
- `id` (PK), `issue_id` (FK → `issues(id)` `CASCADE`), `actor_id` (FK → `users(id)` `RESTRICT`), `action_type` (`ENUM`), `field_name`, `old_value`, `new_value`, `details`, `created_at`, index `(issue_id, created_at)`.

### 7. `issue_assignments`
- `id` (PK), `issue_id` (FK → `issues(id)` `CASCADE`), `assignee_id` (FK → `users(id)` `RESTRICT`), `assigned_by` (FK → `users(id)` `RESTRICT`), `assigned_at`, `unassigned_at`, `notes`, index `(issue_id, unassigned_at)`.

## SQL Techniques Demonstrated
- Parameterized `PreparedStatement` across every query.
- Multi-table `JOIN`s (`issues` + `projects` + `users` for reporter & assignee).
- Correlated subqueries in `ProjectDaoImpl` for issue & member counts.
- `GROUP BY`, `HAVING`, `COUNT`, `SUM(CASE ...)`, and `AVG(TIMESTAMPDIFF(MINUTE, created_at, resolved_at) / 60.0)` in `AnalyticsDaoImpl`.
