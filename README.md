# DevTrack – Developer Bug and Issue Tracking System

DevTrack is a lightweight, role-based desktop bug and issue tracking platform built with **Java 21**, **Core Java + JDBC**, **MySQL 8**, **Java Swing (FlatLaf + JFreeChart)**, **Maven**, and **JUnit 5**. Inspired by Jira and GitHub Issues, it enables project managers, developers, and testers to report bugs, manage assignments, enforce workflow transitions, prioritize work using transparent business rules, and analyze resolution metrics.

---

## Key Highlights

- **Layered Clean Architecture:** Strict separation across `model`, `dao`, `service`, `controller`, and `view` layers.
- **Role-Based Access Control (RBAC):** Distinct permissions for **Admin / Project Manager**, **Developer**, and **Tester** enforced in the service layer.
- **Relational MySQL 8 Persistence:** 7 normalized (3NF) tables with foreign keys, composite indexes, `PreparedStatement` queries, and atomic JDBC transactions.
- **Rule-Based Prioritization Engine:** Deterministic scoring combining severity, priority, overdue status, unresolved age, and reopened regression state.
- **Modern Swing UI:** FlatLaf light theme, sidebar navigation, sortable/filterable tables, colored status/severity badges, and JFreeChart analytics.
- **Security Best Practices:** BCrypt password hashing (`jBCrypt`), externalized database credentials, input validation, and parameterized SQL.

---

## Documentation Index

- [PROJECT_ARCHITECTURE.md](PROJECT_ARCHITECTURE.md) — 5-layer architecture, package map, transactions, RBAC, and priority rules
- [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md) — Normalized MySQL 8 schema, constraints, indexes, and SQL analytics patterns
- [ER_DIAGRAM.md](ER_DIAGRAM.md) — Entity-Relationship diagram and cardinality reference
- [SETUP_GUIDE.md](SETUP_GUIDE.md) — Prerequisites, database setup, externalized configuration, and run commands
- [FEATURES.md](FEATURES.md) — Complete feature catalog by user role

---

## Quick Start

1. **Create the MySQL 8 Schema:**
   ```sql
   SOURCE sql/schema.sql;
   ```
2. **Configure Database Credentials:**
   Copy `src/main/resources/config/db.properties.example` to `config/db.properties` and update `db.url`, `db.username`, and `db.password` (or set `DEVTRACK_DB_URL`, `DEVTRACK_DB_USER`, `DEVTRACK_DB_PASSWORD`).
3. **Run Tests:**
   ```bash
   mvn test
   ```
4. **Launch DevTrack:**
   ```bash
   mvn exec:java
   ```
5. **First-Time Login:**
   On an empty database, click **First-Time Setup: Create Admin** on the sign-in screen to create your initial Administrator account.

---

## Screenshots (Placeholders)

> Add captured UI screenshots under `docs/screenshots/` to populate your portfolio showcase.

| Screen | Preview |
|---|---|
| Login & First-Time Admin Setup | `![Login Screen](docs/screenshots/login.png)` |
| Analytics Dashboard & Charts | `![Dashboard](docs/screenshots/dashboard.png)` |
| Issues Board & Priority Attention | `![Issues View](docs/screenshots/issues.png)` |
| Issue Details, Comments & Audit Trail | `![Issue Details](docs/screenshots/issue-detail.png)` |
| Projects & Progress Tracking | `![Projects View](docs/screenshots/projects.png)` |
