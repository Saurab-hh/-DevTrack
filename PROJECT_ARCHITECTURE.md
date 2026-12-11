# Project Architecture – DevTrack

## Overview

DevTrack uses a **5-layer desktop architecture** designed for maintainability, testability, and clear separation of responsibilities without external web frameworks or microservices.

```text
View Layer (Swing + FlatLaf + JFreeChart)
   │
   ▼
Controller Layer (Auth, User, Project, Issue, Dashboard)
   │
   ▼
Service Layer (RBAC, Validation, Transactions, PriorityEngine, Analytics)
   │
   ▼
DAO Layer (JDBC Interfaces + PreparedStatement Implementations)
   │
   ▼
Model Layer (Entities, Enums, Filter/Stats DTOs) + MySQL 8
```

---

## Package Structure

| Package | Responsibility |
|---|---|
| `com.devtrack` | Application entry point (`Main`) |
| `com.devtrack.config` | Externalized configuration (`DatabaseConfig`), JDBC & transaction manager (`ConnectionManager`), wiring (`AppContext`) |
| `com.devtrack.exception` | Typed domain exceptions (`DatabaseException`, `AuthenticationException`, `AuthorizationException`, `ValidationException`, `EntityNotFoundException`, `InvalidTransitionException`) |
| `com.devtrack.model` | Core entities (`User`, `Project`, `ProjectMember`, `Issue`, `Comment`, `IssueActivity`, `IssueAssignment`) |
| `com.devtrack.model.enums` | Domain enums (`Role`, `ProjectStatus`, `ProjectRole`, `IssueType`, `Severity`, `Priority`, `IssueStatus`, `ActivityAction`) |
| `com.devtrack.model.dto` | Read/query DTOs (`IssueFilter`, `PriorityEvaluation`, `DashboardMetrics`, `DeveloperWorkload`, `ProjectStats`) |
| `com.devtrack.dao` | Repository contracts (`UserDao`, `ProjectDao`, `ProjectMemberDao`, `IssueDao`, `CommentDao`, `IssueActivityDao`, `IssueAssignmentDao`, `AnalyticsDao`) |
| `com.devtrack.dao.impl` | Pure JDBC `PreparedStatement` implementations + shared `JdbcHelper` |
| `com.devtrack.service` | Business workflows, `AuthorizationService`, `PriorityEngine`, and transaction boundaries |
| `com.devtrack.controller` | Mediates Swing actions to service methods |
| `com.devtrack.util` | `PasswordHasher` (BCrypt), `InputValidator`, `DateUtil` |
| `com.devtrack.view` | `LoginFrame`, `MainFrame`, theme utilities, reusable components, panels, and dialogs |

---

## Key Architectural Patterns

### 1. Service-Layer RBAC (`AuthorizationService`)
Permissions are enforced inside services (not merely hidden in UI buttons):
- **Admin / Project Manager:** User CRUD, Project CRUD, Project member management, Issue assignment/reassignment, Issue deletion, full workflow transitions.
- **Developer:** View issues, transition assigned issues (`OPEN`/`REOPENED` → `IN_PROGRESS` → `RESOLVED`) with mandatory resolution notes, add comments.
- **Tester:** Report issues, edit severity/priority/details, verify `RESOLVED` → `CLOSED`, reopen `RESOLVED`/`CLOSED` → `REOPENED` with mandatory reason, add comments.

### 2. Transaction Management (`ConnectionManager`)
Operations spanning multiple tables execute via `executeInTransaction(...)` (`autoCommit = false`, `commit()`, `rollback()` on failure):
- Creating a project also inserts the creator as a `MANAGER` in `project_members`.
- Creating an issue generates a project-scoped `issue_code`, inserts the issue, logs `CREATED` in `issue_activity`, and optionally records initial `issue_assignments` + `ASSIGNED` activity.
- Reassigning an issue closes the active `issue_assignments` row, inserts a new assignment row, updates `issues.assignee_id`, and writes an `issue_activity` entry.
- Posting a comment inserts into `comments` and logs `COMMENT_ADDED` in `issue_activity`.

### 3. Transparent Rule-Based Prioritization (`PriorityEngine`)
Active issues are scored deterministically from inspectable rules:
- **Base Severity:** `CRITICAL (+40)`, `HIGH (+25)`, `MEDIUM (+15)`, `LOW (+5)`
- **Base Priority:** `URGENT (+30)`, `HIGH (+20)`, `MEDIUM (+10)`, `LOW (+5)`
- **Critical + High/Urgent Synergy:** `+15`
- **Due Date Escalation:** Overdue past `due_date` (`+25`), or due within 48 hours (`+10`)
- **Unresolved Age:** Open 7–13 days (`+10`), open 14+ days (`+20`)
- **Regression State:** `REOPENED` (`+10`)
- **Resolved / Closed:** `0` (`AttentionLevel.LOW`)

Attention thresholds: `>= 70 IMMEDIATE`, `>= 45 HIGH`, `>= 25 NORMAL`, `< 25 LOW`.
