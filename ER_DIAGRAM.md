# Entity-Relationship Diagram – DevTrack

```mermaid
erDiagram
    USERS ||--o{ PROJECTS : "creates (created_by)"
    USERS ||--o{ PROJECT_MEMBERS : "participates"
    PROJECTS ||--o{ PROJECT_MEMBERS : "includes"
    PROJECTS ||--o{ ISSUES : "contains"
    USERS ||--o{ ISSUES : "reports (reporter_id)"
    USERS ||--o{ ISSUES : "assigned (assignee_id)"
    ISSUES ||--o{ COMMENTS : "has"
    USERS ||--o{ COMMENTS : "authors"
    ISSUES ||--o{ ISSUE_ACTIVITY : "tracks"
    USERS ||--o{ ISSUE_ACTIVITY : "performs"
    ISSUES ||--o{ ISSUE_ASSIGNMENTS : "records"
    USERS ||--o{ ISSUE_ASSIGNMENTS : "receives / assigns"

    USERS {
        bigint id PK
        varchar username UK
        varchar email UK
        varchar full_name
        varchar password_hash
        enum role
        boolean is_active
        timestamp created_at
        timestamp updated_at
    }

    PROJECTS {
        bigint id PK
        varchar project_key UK
        varchar name UK
        text description
        enum status
        date start_date
        date target_end_date
        bigint created_by FK
        timestamp created_at
        timestamp updated_at
    }

    PROJECT_MEMBERS {
        bigint id PK
        bigint project_id FK
        bigint user_id FK
        enum project_role
        timestamp joined_at
    }

    ISSUES {
        bigint id PK
        varchar issue_code UK
        bigint project_id FK
        varchar title
        text description
        enum issue_type
        enum severity
        enum priority
        enum status
        bigint reporter_id FK
        bigint assignee_id FK
        text resolution_notes
        date due_date
        timestamp created_at
        timestamp updated_at
        timestamp resolved_at
        timestamp closed_at
    }

    COMMENTS {
        bigint id PK
        bigint issue_id FK
        bigint author_id FK
        text body
        timestamp created_at
        timestamp updated_at
    }

    ISSUE_ACTIVITY {
        bigint id PK
        bigint issue_id FK
        bigint actor_id FK
        enum action_type
        varchar field_name
        varchar old_value
        varchar new_value
        varchar details
        timestamp created_at
    }

    ISSUE_ASSIGNMENTS {
        bigint id PK
        bigint issue_id FK
        bigint assignee_id FK
        bigint assigned_by FK
        timestamp assigned_at
        timestamp unassigned_at
        varchar notes
    }
```
