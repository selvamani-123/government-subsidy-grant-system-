# 08 · LOCAL SETUP GUIDE
**Government Subsidy & Grant Management System — AnudanSetu**
*Audit Pass 1 · Generated: 2026-11-16*

---

## A. Prerequisites (Install These First)

| Requirement | Version | How to verify |
|---|---|---|
| **Java JDK** | 17 or higher (project uses Java 17 per pom.xml; footer claims Java 26, use whichever you have ≥ 17) | `java -version` |
| **PostgreSQL** | 13 or higher | `psql --version` |
| **Maven** | 3.9+ **OR** use the included `mvnw` / `mvnw.cmd` wrapper (no install needed) | `./mvnw --version` |
| **Git** | Any recent version | `git --version` |
| **Internet access** | Required for Maven to download dependencies on first build | — |

> [!NOTE]
> There is **no Node.js, npm, or frontend build step** required. The frontend is a static HTML/CSS/JS file served directly by Spring Boot.

---

## B. Step-by-Step Local Setup

### Step 1 — Clone the repository

```bash
git clone https://github.com/prerna2413/government-subsidy-grant-system.git
cd government-subsidy-grant-system
```

---

### Step 2 — Create the PostgreSQL database

```sql
-- Connect to PostgreSQL as a superuser (e.g., psql -U postgres)
CREATE DATABASE anudansetu;
CREATE USER anudansetu_user WITH PASSWORD 'your_password_here';
GRANT ALL PRIVILEGES ON DATABASE anudansetu TO anudansetu_user;
-- PostgreSQL 15+ also requires:
\c anudansetu
GRANT ALL ON SCHEMA public TO anudansetu_user;
```

---

### Step 3 — Create local configuration file

Create the file `src/main/resources/application-local.properties`:

```properties
# PostgreSQL connection
spring.datasource.url=jdbc:postgresql://localhost:5432/anudansetu
spring.datasource.username=anudansetu_user
spring.datasource.password=your_password_here

# Optional: override JWT secret (must be >= 32 characters)
# app.jwt.secret=change-this-to-a-secure-random-string-32chars+

# Optional: override demo user password (default: Demo@1234)
# app.demo.password=Demo@1234

# Optional: override integration API key
# app.integration.api-key=dev-integration-key-change-me
```

> [!IMPORTANT]
> This file is ignored by `.gitignore`. Never commit it.
> The `spring.profiles.active=local` is already set in `application.properties`, so this file will be loaded automatically.

---

### Step 4 — Build the application

On Windows (PowerShell):
```powershell
.\mvnw.cmd clean package -DskipTests
```

On Linux/macOS:
```bash
./mvnw clean package -DskipTests
```

This will:
- Download all Maven dependencies (~100 MB on first run)
- Compile all Java source files
- Package everything into `target/platform-0.0.1-SNAPSHOT.jar`

---

### Step 5 — Run the application

```powershell
.\mvnw.cmd spring-boot:run
```

Or run the JAR directly:
```powershell
java -jar target\platform-0.0.1-SNAPSHOT.jar
```

**Expected startup output:**
```
  .   ____          _            __ _ _
 /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
...
Flyway Community Edition ... will be used by default.
Successfully applied 12 migrations to schema "public" ...
DemoUserSeeder - seeding admin
DemoUserSeeder - seeding field1
...
Tomcat started on port 8080
Started PlatformApplication in X.XXX seconds
```

---

### Step 6 — Access the application

Open your browser and navigate to:
```
http://localhost:8080
```

You should see the **AnudanSetu** login page.

---

## C. Demo Login Credentials

| Username | Password | Role | District |
|---|---|---|---|
| `admin` | `Demo@1234` | ADMINISTRATOR | State-level (all districts) |
| `field1` | `Demo@1234` | FIELD_OFFICER | Pune |
| `district1` | `Demo@1234` | DISTRICT_OFFICER | Pune |
| `finance1` | `Demo@1234` | FINANCE_APPROVER | Pune |
| `district2` | `Demo@1234` | DISTRICT_OFFICER | Mumbai |

> There is no seeded BENEFICIARY-role user. You must register one through the application.

---

## D. First-Time Data Setup

After logging in as `admin`, you must create at least one Scheme before the system is functional:

1. **Create a Scheme** (Schemes → New Scheme)
2. **Add eligibility rules** (at least one KNOCKOUT and optionally WEIGHTED rules)
3. **Add disbursement rules** (percentages must total 100%)
4. **Allocate budget** to districts (at least one district)
5. **Publish the scheme** (lifecycle: DRAFT → ACTIVE)

Then log in as `field1` or `district1` to register a beneficiary and submit an application.

---

## E. Running Tests

```powershell
.\mvnw.cmd test
```

> [!WARNING]
> The test `PlatformApplicationTests` will attempt to start the Spring context. It requires a configured database connection. Without `application-local.properties`, the test will fail with a `DataSourceProperties` error.

---

## F. Configuration Summary Table

| Property | File | Required | Default |
|---|---|---|---|
| `spring.datasource.url` | application-local.properties | **YES** | None |
| `spring.datasource.username` | application-local.properties | **YES** | None |
| `spring.datasource.password` | application-local.properties | **YES** | None |
| `app.jwt.secret` | application-local.properties | No | `dev-only-secret-change-me-in-production-0123456789` |
| `app.demo.password` | application-local.properties | No | `Demo@1234` |
| `app.integration.api-key` | application-local.properties | No | `dev-integration-key-change-me` |
| `app.upload-dir` | application.properties | No | `uploads` |

---

## G. Troubleshooting

| Problem | Likely Cause | Solution |
|---|---|---|
| `Connection refused` on startup | PostgreSQL not running | Start PostgreSQL service |
| `role "anudansetu_user" does not exist` | DB user not created | Run Step 2 |
| `Flyway migration failed` | Schema conflicts | Drop and recreate the database |
| `app.jwt.secret must be at least 32 characters` | Custom secret too short | Use a longer secret |
| `Could not find resource spring.factories` | Spring Boot 4 jar not downloaded | Re-run `mvnw clean package` |
| Login page shows but login fails | DemoUserSeeder didn't run | Check `spring.profiles.active=local` in `application.properties` |
| Font not loading | No internet connection | Acceptable — app uses system fonts as fallback |
