# Features – DevTrack

## 1. Authentication & Security
- BCrypt password hashing (`jBCrypt`, work factor 12) for all user accounts.
- Secure login & logout flow with active/inactive account checks.
- First-time Admin bootstrap dialog when no users exist in MySQL.
- Role-based access control (RBAC) enforced in `AuthorizationService`.
- PreparedStatement SQL parameterization and input validation across all forms.

## 2. Role Capabilities

### Admin / Project Manager
- Create, edit, and delete software projects with progress tracking.
- Add and remove team members on projects with project-specific roles.
- Create, edit, and manage user accounts (`ADMIN`, `DEVELOPER`, `TESTER`).
- Assign and reassign issues to active developers with assignment history tracking.
- Monitor analytics dashboard, developer workload, and project-wise statistics.

### Developer
- View all issues and filter quickly to **My Assigned Issues**.
- Start work (`OPEN` / `REOPENED` → `IN_PROGRESS`) and resolve issues (`→ RESOLVED`).
- Record mandatory resolution details explaining the fix.
- Collaborate via comments and inspect full activity history.

### Tester
- Report bugs, features, and tasks with severity (`CRITICAL`–`LOW`) and priority (`URGENT`–`LOW`).
- Verify resolved fixes (`RESOLVED` → `CLOSED`).
- Reopen unresolved or regressed issues (`RESOLVED` / `CLOSED` → `REOPENED`) with mandatory reason.
- Add comments and inspect chronological audit logs.

## 3. Issue Tracking & Rule-Based Prioritization
- Auto-generated project-prefixed issue codes (e.g., `DEV-1`, `DEV-2`).
- Search by issue ID/code or title; filter by project, status, severity, priority, and assignee.
- Sortable Swing tables with colored status, severity, priority, and attention badges.
- Transparent `PriorityEngine` rule breakdown explaining why an issue needs immediate or escalated attention.
- Chronological `issue_activity` audit log and `issue_assignments` history per issue.

## 4. Analytics Dashboard
- Live KPI cards: Total Issues, Open/Reopened, In Progress, Resolved/Closed, Critical Active Bugs, and Average Resolution Time (hours).
- JFreeChart visualizations: Issues by Status pie chart and Developer Issue Workload bar chart.
- Project-wise statistics table with completion percentage and average resolution time.
