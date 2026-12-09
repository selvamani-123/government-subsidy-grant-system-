# AnudanSetu (अनुदान सेतु) — Government Subsidy & Grant Disbursement System

An enterprise-grade government subsidy and grant lifecycle management platform built with **Spring Boot**, **PostgreSQL**, **Flyway**, and a **zero-build Vanilla JavaScript SPA**. Designed for state-level welfare and agricultural subsidy administration, AnudanSetu tracks every grant from scheme definition through eligibility scoring, field inspection, two-level approval, treasury disbursement, compliance proof verification, and public citizen tracking.

---

## Table of Contents

- [Key Capabilities & Lifecycle](#key-capabilities--lifecycle)
- [Architecture & Flow Diagrams](#architecture--flow-diagrams)
- [Technology Stack](#technology-stack)
- [Project Structure](#project-structure)
- [User Roles & Access Control](#user-roles--access-control)
- [Security & Financial Safety Controls](#security--financial-safety-controls)
- [Database Schema & Migrations](#database-schema--migrations)
- [API Endpoints Overview](#api-endpoints-overview)
- [Local Setup & Running](#local-setup--running)
- [Testing](#testing)
- [Documentation Index](#documentation-index)

---

## Key Capabilities & Lifecycle

AnudanSetu enforces a complete, auditable 12-stage subsidy workflow:

1. **Scheme Configuration & Versioning** — Administrators define schemes (`DRAFT` → `ACTIVE` → `CLOSED`), grant limits, knockout/weighted eligibility rules, required documents, and percentage-based instalment release conditions.
2. **Regional Budget Allocation** — District-wise budget pools (`allocated`, `reserved`, `committed`, `disbursed`) with pessimistic locking to prevent state or district over-allocation.
3. **Beneficiary Registration** — Citizen intake with national ID SHA-256 hashing, masked last-4 display, and `app_user` linkage for tenant isolation.
4. **Application Submission & Document Upload** — Strict duplicate prevention per active scheme and content-verified file uploads (`PDF`, `JPG`, `PNG`, max 5 MB, SHA-256 checksummed).
5. **Automated Eligibility Scoring** — Evaluates knockout rules and weighted scoring criteria against applicant data.
6. **Field Verification** — District-scoped field officers inspect sites and submit verification reports.
7. **District Officer Review** — District review decisions (`APPROVE`, `RETURN`, `REJECT`) with full workflow audit history.
8. **Finance Approval & Payment Scheduling** — Finance approvers sanction applications, committing district budget and generating the multi-instalment payment schedule.
9. **Disbursement & Treasury Integration** — Releases `READY` instalments with explicit mock simulation isolation (`is_simulated`), plus ISO 20022 `pain.001.001.09` batch generation and settlement return rollback.
10. **Compliance & Utilization Proof** — Beneficiaries and field officers submit utilization proofs / certificates before releasing subsequent tranches; overdue checks suspend non-compliant instalments.
11. **Public Application Tracking** — Unauthenticated tracking endpoint (`POST /api/public/track`) for citizens to monitor application status and next steps.
12. **Analytics, GIS Telemetry & Audit Dossier** — Scheme-level analytics, 36-district Maharashtra GIS telemetry rollup, and statutory security audit dossier reporting.

---

## Architecture & Flow Diagrams

### System Architecture

```mermaid
flowchart TB
    subgraph Clients["Client & External Layer"]
        SPA["Vanilla JS SPA\n(index.html + app.js)"]
        Public["Public Citizen Portal\n(/api/public/track)"]
        Ext["External Treasury / Systems\n(X-API-Key)"]
    end

    subgraph App["Spring Boot 4.1.2 (Embedded Tomcat)"]
        Sec["Spring Security Layer\nStateless HS256 JWT | LoginRateLimiter | CurrentUser"]

        subgraph Domain["REST Controllers & Domain Services"]
            S1["Scheme, Rules & Budget\n(Scheme / Rule / Budget)"]
            S2["Intake, Docs & Scoring\n(Beneficiary / Application / Document / Scoring)"]
            S3["Verification & Review\n(Field Verification / District Review)"]
            S4["Finance & Treasury\n(Finance / Disbursement / ISO 20022 Treasury)"]
            S5["Compliance & Insights\n(Compliance / GIS / Analytics)"]
        end

        Data["Spring Data JPA & JdbcTemplate\n(Pessimistic Locking & Audit Trail)"]
    end

    DB[("PostgreSQL Database\nFlyway Migrations V1–V14")]

    SPA -->|HTTPS / JWT| Sec
    Public -->|No Auth| Sec
    Ext -->|X-API-Key| Sec
    Sec --> Domain
    Domain --> Data
    Data -->|JDBC| DB
```

### Subsidy & Grant Lifecycle Flow

```mermaid
flowchart LR
    A["1. Scheme & Budget\n(DRAFT -> ACTIVE)"] --> B["2. Beneficiary & Intake\n(Docs + SHA-256)"]
    B --> C["3. Automated\nEligibility Scoring"]
    C --> D["4. Field\nVerification"]
    D --> E{"5. District\nReview"}
    E -->|RETURN| B
    E -->|REJECT| R["Closed / Rejected"]
    E -->|APPROVE| F["6. Finance Sanction\n& Budget Commit"]
    F --> G["7. Instalment\nSchedule"]
    G --> H["8. Treasury Disbursement\n(Simulated / ISO 20022)"]
    H -->|NACK Return| F
    H -->|Settled| I["9. Compliance &\nUtilization Proof"]
    I -->|Verified & More Tranches| H
    I -->|Overdue| S["Suspended"]
    I -->|Final Tranche Done| Z["Grant Completed"]
```

---

## Technology Stack

| Layer | Technology |
|---|---|
| **Language** | Java 17 |
| **Backend Framework** | Spring Boot `4.1.2` (Spring WebMVC, Spring Data JPA / Hibernate, JdbcTemplate, Bean Validation) |
| **Security** | Spring Security, OAuth2 Resource Server, Nimbus JOSE HS256 JWT, BCrypt |
| **Database & Migrations** | PostgreSQL (runtime), Flyway (`V1`–`V14`), H2 in PostgreSQL mode (test profile) |
| **Frontend** | HTML5, CSS3, Vanilla JavaScript SPA (`src/main/resources/static/` — no Node.js build required) |
| **Build & Test** | Maven (`mvnw` / `mvnw.cmd`), JUnit 5 / Maven Surefire, MockMvc |

---

## Project Structure

```text
government-subsidy-grant-system/
├── docs/
│   ├── database/
│   │   └── schema-complete.sql             # Consolidated PostgreSQL schema script
│   ├── engineering/                        # Phase 1–5 implementation, security, DB, API & test reports
│   ├── report/                             # Priority contribution plan PDF
│   └── repository-audit/                   # Detailed baseline audit reports (00–13)
├── src/
│   ├── main/
│   │   ├── java/com/subsidy/platform/
│   │   │   ├── analytics/                  # Scheme analytics & KPI aggregation
│   │   │   ├── budget/                     # Regional budget allocation, reservation & rollback
│   │   │   ├── compliance/                 # Utilization proof submission, verification & overdue checks
│   │   │   ├── disbursement/               # Instalment scheduling, payment release & simulation flags
│   │   │   ├── document/                   # Magic-byte validated file upload/download & SHA-256 checks
│   │   │   ├── finance/                    # Finance sanctioning decisions
│   │   │   ├── gis/                        # 36-district Maharashtra GIS telemetry APIs
│   │   │   ├── intake/                     # Beneficiaries, applications & workflow audit trail
│   │   │   ├── integration/                # External API-key protected treasury & lookup endpoints
│   │   │   ├── organisation/               # Regions & districts lookup
│   │   │   ├── review/                     # District officer review actions
│   │   │   ├── rules/                      # Eligibility criteria, doc requirements & lifecycle checks
│   │   │   ├── scheme/                     # Scheme CRUD & versioning
│   │   │   ├── scoring/                    # Eligibility assessment engine
│   │   │   ├── security/                   # JWT config, SecurityConfig, CurrentUser, LoginRateLimiter, Audit
│   │   │   ├── tracking/                   # Public tracking portal endpoint
│   │   │   ├── treasury/                   # ISO 20022 XML batching & settlement return processing
│   │   │   └── verification/               # Field verification task queue & reporting
│   │   └── resources/
│   │       ├── db/migration/               # Flyway migrations V1 through V14
│   │       ├── static/                     # Frontend SPA (index.html, css/app.css, js/app.js)
│   │       └── application.properties      # Core Spring, rate-limit & treasury mode defaults
│   └── test/
│       ├── java/com/subsidy/platform/      # Unit & integration test suites
│       └── resources/
│           └── application-test.properties # In-memory H2 PostgreSQL-mode test configuration
├── pom.xml
├── mvnw / mvnw.cmd
└── README.md
```

---

## User Roles & Access Control

| Role | Responsibilities | Scope |
|---|---|---|
| `ADMINISTRATOR` | Create/activate schemes, configure rules, allocate regional budgets, run overdue compliance checks, view analytics | State-wide |
| `FIELD_OFFICER` | Register beneficiaries/applications, upload documents, conduct field verification tasks, submit compliance proofs | Assigned District |
| `DISTRICT_OFFICER` | Trigger eligibility scoring, review verified applications (`APPROVE`/`RETURN`/`REJECT`), verify compliance proofs | Assigned District |
| `FINANCE_APPROVER` | Make final finance sanction decisions, trigger instalment disbursements | State / District |
| `BENEFICIARY` | Register/view own profile (`/api/beneficiaries/me`), submit own applications, upload documents, submit compliance proofs | Strictly Own Records |

- **External Systems (`/api/integration/**`)**: Authenticated via constant-time `X-API-Key` validation in `IntegrationController`.
- **Public Tracking (`/api/public/track`)**: Open endpoint requiring no login.

---

## Security & Financial Safety Controls

### 1. Beneficiary-Level Data Isolation (P0.1)
- Database link (`beneficiary.user_id` -> `app_user.id`) prevents anonymous/unowned beneficiary drift.
- `AuthService` injects the `beneficiaryId` claim into HS256 JWT tokens upon login.
- `CurrentUser.checkBeneficiary()` enforces strict server-side ownership across `BeneficiaryService`, `ApplicationService`, and `DocumentService`, blocking cross-beneficiary IDOR access with `HTTP 403 Forbidden`.
- Added `GET /api/beneficiaries/me` for safe self-service citizen profile lookup.

### 2. Login Rate Limiting & Brute-Force Protection (P0.2)
- `LoginRateLimiter` enforces thread-safe sliding-window throttling prior to database and BCrypt verification:
  - **Per-Account Lockout**: Locks normalized usernames after **5** failed attempts within **15 minutes** for **15 minutes** (`HTTP 429 Too Many Requests`).
  - **Per-IP Lockout**: Blocks client IP addresses after **20** aggregate failed attempts across accounts.
  - **Auto-Reset**: Successful login clears failure counters immediately; authentication failures return generic messages to prevent user enumeration.

### 3. Mock Treasury Safety & Financial Isolation (P0.3)
- `disbursement_installment.is_simulated` explicitly separates simulated disbursements (`TRSY-` references) from live banking settlement records.
- Configured via `treasury.mode` (`SIMULATED` or `REAL`) and `treasury.simulation.enabled`: if set to `REAL` with simulation disabled and no live gateway configured, disbursement requests fail closed with `HTTP 503 Service Unavailable`.
- Frontend SPA renders `[SIMULATED]` badges clearly on simulated instalment cards and payment history rows.
- Rejected bank settlement returns (`NACK`) atomically roll back `disbursed` balances to `committed` regional budgets.

---

## Database Schema & Migrations

Flyway automatically runs versioned migrations from `src/main/resources/db/migration/` on startup against PostgreSQL (`spring.jpa.hibernate.ddl-auto=validate`):

| Version | Script | Purpose |
|---|---|---|
| `V1`–`V4` | Core Tables | Regions, districts, roles, users, schemes, regional budgets, beneficiaries, applications |
| `V5`–`V8` | Workflow & Rules | Land area field, eligibility assessments, verification tasks, finance review status |
| `V9`–`V12` | Disbursement & Docs | Approval stages, disbursement instalments, compliance submissions, rule descriptions, documents |
| `V13` | `V13__beneficiary_user_link_and_indexes.sql` | Adds `beneficiary.user_id` FK, partial unique index, and query indexes on applications/payments/audit |
| `V14` | `V14__add_simulated_flag_to_installment.sql` | Adds `is_simulated` (`BOOLEAN NOT NULL DEFAULT TRUE`) and index to `disbursement_installment` |

> **Manual Schema Reference:** A consolidated schema script is also available at [docs/database/schema-complete.sql](docs/database/schema-complete.sql).

---

## API Endpoints Overview

| Domain | Key Endpoints |
|---|---|
| **Auth & Security** | `POST /api/auth/login`, `GET /api/v1/security/audit/dossier` |
| **Public Tracking** | `POST /api/public/track` |
| **Organisation** | `GET /api/districts` |
| **Schemes & Budgets** | `GET/POST /api/schemes`, `GET /api/schemes/{id}`, `GET/POST /api/schemes/{id}/rules`, `GET /api/schemes/{id}/readiness`, `POST /api/schemes/{id}/lifecycle`, `GET/POST /api/schemes/{schemeId}/budgets` |
| **Intake & Beneficiaries** | `GET/POST /api/beneficiaries`, `GET /api/beneficiaries/me`, `GET /api/beneficiaries/{id}`, `GET/POST /api/applications`, `GET /api/applications/{id}`, `GET /api/applications/{id}/history` |
| **Documents** | `POST /api/applications/{id}/documents`, `GET /api/applications/{id}/documents`, `GET /api/documents/{docId}/download` |
| **Scoring, Field & Review** | `POST /api/applications/{id}/score`, `GET /api/applications/{id}/assessment`, `GET /api/verification/tasks`, `POST /api/verification/tasks/{id}/report`, `GET /api/applications/{id}/verification-report`, `POST /api/applications/{id}/review`, `GET /api/applications/{id}/reviews` |
| **Finance & Disbursements** | `POST /api/applications/{id}/finance-decision`, `GET /api/applications/{id}/installments`, `POST /api/installments/{id}/pay` |
| **Compliance** | `POST /api/installments/{id}/proof`, `POST /api/compliance/submissions/{id}/verify`, `POST /api/compliance/check-overdue`, `GET /api/applications/{id}/submissions` |
| **Analytics & GIS** | `GET /api/analytics/schemes/{schemeId}`, `GET /api/v1/gis/districts/telemetry`, `GET /api/v1/gis/districts/{districtCode}`, `GET /api/v1/gis/districts/summary` |
| **Treasury ISO 20022** | `GET /api/v1/treasury/batch/iso20022`, `GET /api/v1/treasury/batch/iso20022/download`, `POST /api/v1/treasury/batch/process-return`, `GET /api/v1/treasury/batch/sample-returns`, `GET /api/v1/treasury/batch/history`, `GET /api/v1/treasury/batch/returns/history` |
| **External Integration** | `POST /api/integration/treasury/payment-status`, `GET /api/integration/schemes/{id}/disbursements`, `POST /api/integration/beneficiaries/lookup` |

---

## Local Setup & Running

### 1. Prerequisites
- **Java JDK 17** or higher (`java -version`)
- **PostgreSQL 13+** (`psql --version`)
- **Git**
- *(No Node.js/npm required — static assets are served directly by Spring Boot.)*

### 2. Create Database
```sql
CREATE DATABASE anudansetu;
CREATE USER anudansetu_user WITH PASSWORD 'your_secure_password';
GRANT ALL PRIVILEGES ON DATABASE anudansetu TO anudansetu_user;
\c anudansetu
GRANT ALL ON SCHEMA public TO anudansetu_user;
```

### 3. Configure Local Properties
Create `src/main/resources/application-local.properties` (this file is git-ignored; never commit credentials):

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/anudansetu
spring.datasource.username=anudansetu_user
spring.datasource.password=your_secure_password

# Optional overrides for local development
# app.jwt.secret=change-this-to-a-secure-random-string-at-least-32-chars
# app.demo.password=Demo@1234
# app.integration.api-key=dev-integration-key-change-me
```

### 4. Build & Run

**Windows (PowerShell):**
```powershell
.\mvnw.cmd clean package -DskipTests
.\mvnw.cmd spring-boot:run
```

**Linux / macOS:**
```bash
./mvnw clean package -DskipTests
./mvnw spring-boot:run
```

Once started, open **`http://localhost:8080`** in your browser.

### 5. Local Demo Users
When `spring.profiles.active=local` (the default in `application.properties`), `DemoUserSeeder` seeds local test accounts using `app.demo.password` (default `Demo@1234`):

| Username | Role | Scope |
|---|---|---|
| `admin` | `ADMINISTRATOR` | State-wide |
| `field1` | `FIELD_OFFICER` | District 1 |
| `district1` | `DISTRICT_OFFICER` | District 1 |
| `district2` | `DISTRICT_OFFICER` | District 2 |
| `finance1` | `FINANCE_APPROVER` | District 1 |

### 6. Key Configuration Properties

| Property | Default | Description |
|---|---|---|
| `security.login.max-failed-attempts` | `5` | Failed login threshold before account lockout |
| `security.login.window-minutes` | `15` | Rolling window for failed attempt tracking |
| `security.login.block-duration-minutes` | `15` | Lockout duration after threshold breach |
| `security.login.ip-max-attempts` | `20` | Failed attempt threshold per client IP |
| `treasury.mode` | `SIMULATED` | Treasury mode (`SIMULATED` or `REAL`) |
| `treasury.simulation.enabled` | `true` | Enables simulated mock treasury payouts |
| `app.upload-dir` | `uploads` | Local directory for uploaded beneficiary documents |

---

## Testing

The automated test suite runs offline using an in-memory **H2** database configured in PostgreSQL compatibility mode (`src/test/resources/application-test.properties`).

Run all tests:

```powershell
# Windows
.\mvnw.cmd test
```

```bash
# Linux / macOS
./mvnw test
```

### Test Suites
- `BeneficiaryIsolationTest` (6 tests) — Verifies IDOR prevention across beneficiary profiles, `/me`, applications, and documents.
- `LoginRateLimitingTest` (5 tests) — Verifies account lockout thresholds, username normalization, IP throttling, and success reset.
- `FinancialSafetyAndTreasuryTest` (4 tests) — Verifies `isSimulated` flags, `503` rejection when real treasury is unconfigured, ISO 20022 XML generation, and NACK settlement rollback.
- `TreasuryAndGisIntegrationTest` (4 tests) — Verifies ISO 20022 batch endpoints, settlement return processing, 36-district GIS telemetry, and security audit dossier API.
- `PlatformApplicationTests` (1 test) — Verifies Spring Boot application context initialization.

---

## Documentation Index

- **Engineering & Security Reports (`docs/engineering/`):**
  - [Phase 1–5 Implementation Report](docs/engineering/PHASE_1_TO_5_IMPLEMENTATION_REPORT.md)
  - [Security Implementation Report](docs/engineering/SECURITY_IMPLEMENTATION_REPORT.md)
  - [Database Migration Report](docs/engineering/DATABASE_MIGRATION_REPORT.md)
  - [API Security & Contract Changes](docs/engineering/API_SECURITY_AND_CONTRACT_CHANGES.md)
  - [Test Execution Report](docs/engineering/TEST_EXECUTION_REPORT.md)
- **Repository Baseline Audits (`docs/repository-audit/`):** Full system architecture, business logic, API, database, and local setup guides (`00`–`13`).
