# Setup Guide – DevTrack

## 1. Prerequisites

- **Java 21+** (tested compiling Java 21 bytecode via Maven `--release 21`)
- **Apache Maven 3.9+**
- **MySQL 8.0+** (running locally or accessible over TCP)

---

## 2. Database Initialization

1. Log in to MySQL 8:
   ```bash
   mysql -u root -p
   ```
2. Run the schema script to create the `devtrack` database and all 7 tables:
   ```sql
   SOURCE sql/schema.sql;
   ```
3. *(Optional)* Load sample portfolio demo data (Admin, Developers, Tester, Projects, and Issues — password `DevTrack@2026`):
   ```sql
   SOURCE sql/seed.sql;
   ```
4. *(Optional)* Create a dedicated MySQL user for DevTrack:
   ```sql
   CREATE USER 'devtrack_user'@'localhost' IDENTIFIED BY 'YourStrongPassword!';
   GRANT ALL PRIVILEGES ON devtrack.* TO 'devtrack_user'@'localhost';
   FLUSH PRIVILEGES;
   ```

---

## 3. Externalized Database Configuration

DevTrack never stores database passwords in Java source code. Configure credentials using **either** a properties file or environment variables:

### Option A: `config/db.properties`
1. Copy `src/main/resources/config/db.properties.example` to `config/db.properties` (or `src/main/resources/config/db.properties`, both are git-ignored).
2. Update the values:
   ```properties
   db.url=jdbc:mysql://localhost:3306/devtrack?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
   db.username=devtrack_user
   db.password=YourStrongPassword!
   ```

### Option B: Environment Variables
```powershell
$env:DEVTRACK_DB_URL="jdbc:mysql://localhost:3306/devtrack?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DEVTRACK_DB_USER="devtrack_user"
$env:DEVTRACK_DB_PASSWORD="YourStrongPassword!"
```

---

## 4. Build, Test, and Run

```bash
# Run the JUnit 5 unit test suite
mvn test

# Compile and launch the Swing desktop application
mvn exec:java
```

---

## 5. First-Time Login

When launching against a fresh database (`users` table is empty), the login window displays **First-Time Setup: Create Admin**. Use it to create your initial Admin / Project Manager account, then sign in and add Developers and Testers under **Team & Users**.
