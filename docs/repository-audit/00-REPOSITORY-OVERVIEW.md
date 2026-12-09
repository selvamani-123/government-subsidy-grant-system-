# 00 · REPOSITORY OVERVIEW
**Government Subsidy & Grant Management System — AnudanSetu**
*Audit Pass 1 · Generated: 2026-11-16*

---

## 1. Repository Identity

| Item | Value |
|---|---|
| Repository URL | https://github.com/prerna2413/government-subsidy-grant-system |
| Application name | **AnudanSetu** (अनुदान सेतु — "Subsidy Bridge") |
| Artifact ID | `com.subsidy:platform:0.0.1-SNAPSHOT` |
| Footer note | "a student project built with Java 26, Spring Boot 4 and PostgreSQL" |
| README | 3 lines — minimal, no setup instructions |

---

## 2. Complete Directory Structure

```
government-subsidy-grant-system/
├── .gitattributes
├── .gitignore
├── mvnw / mvnw.cmd                      # Maven wrapper scripts
├── pom.xml                              # Build descriptor
├── README.md                            # 3-line stub
├── .mvn/
│   └── wrapper/
│       └── maven-wrapper.properties     # Points to Maven 3.9.x
└── src/
    ├── main/
    │   ├── java/com/subsidy/platform/
    │   │   ├── PlatformApplication.java # Spring Boot entry point
    │   │   ├── analytics/              # Reporting module
    │   │   ├── budget/                 # Regional budget management
    │   │   ├── compliance/             # Proof-of-work compliance
    │   │   ├── disbursement/           # Instalment payment engine
    │   │   ├── finance/                # Finance approval stage
    │   │   ├── intake/                 # Beneficiary + application intake
    │   │   ├── integration/            # M2M treasury API
    │   │   ├── review/                 # District review stage
    │   │   ├── rules/                  # Scheme rules & lifecycle
    │   │   ├── scheme/                 # Scheme CRUD
    │   │   ├── scoring/                # Eligibility scoring engine
    │   │   ├── security/               # Auth, JWT, demo seeder
    │   │   ├── tracking/               # Public application tracker
    │   │   └── verification/           # Field verification tasks
    │   └── resources/
    │       ├── application.properties   # Main config (profile: local)
    │       ├── db/migration/            # 12 Flyway SQL migrations
    │       └── static/
    │           ├── index.html           # Single-page app shell
    │           ├── css/app.css          # ~40 KB stylesheet
    │           └── js/app.js            # ~114 KB vanilla JS SPA
    └── test/
        └── java/com/subsidy/platform/
            └── PlatformApplicationTests.java  # Minimal smoke test
```

---

## 3. Technology Stack

### Runtime & Framework
| Component | Technology | Version |
|---|---|---|
| Language | Java | 17 (pom.xml) / 26 per footer comment |
| Application Framework | Spring Boot | **4.1.2** |
| Web layer | Spring MVC (spring-boot-starter-webmvc) | 4.1.2 |
| ORM | Spring Data JPA / Hibernate | (via Spring Boot parent) |
| Database migrations | Flyway | (via spring-boot-starter-flyway) |
| Validation | Jakarta Bean Validation | (spring-boot-starter-validation) |
| Security | Spring Security + OAuth2 Resource Server | (spring-boot-starter-security) |
| JWT | Nimbus JOSE JWT | (spring-security-oauth2-jose) |
| Database | **PostgreSQL** | (flyway-database-postgresql + postgresql driver) |
| Build tool | Apache Maven 3 (wrapper) | 3.9.x |
| Package manager | Maven | — |

### Frontend
| Component | Technology |
|---|---|
| Architecture | Vanilla JavaScript SPA (no framework — React/Vue/Angular: **none**) |
| HTML | Single static `index.html` |
| CSS | Custom `app.css` (~40 KB) |
| JS | Single `app.js` (~114 KB, unminified) |
| Fonts | Google Fonts CDN (Noto Sans, Noto Sans Devanagari) |
| Icon set | Inline SVG |
| State | In-memory module-level `S` object |
| Session | `sessionStorage` |

### No External Dependencies (Confirmed Absent)
- No React / Vue / Angular
- No npm / Node.js
- No Lombok (all code is explicit Java)
- No MapStruct
- No Swagger / OpenAPI annotations
- No Redis / Kafka / message brokers
- No email/SMTP integration
- No cloud storage SDK (AWS S3, GCS, Azure)
- No OAuth2 login providers (GitHub, Google, etc.)
- No payment gateway
- No push notification service

---

## 4. Module Responsibilities

| Module (package) | Responsibility |
|---|---|
| `security` | JWT login, password hashing (BCrypt), role extraction, demo user seeding |
| `scheme` | Government scheme CRUD |
| `rules` | Eligibility criteria (KNOCKOUT / WEIGHTED), scheme lifecycle (DRAFT→ACTIVE→CLOSED), disbursement rules |
| `intake` | Beneficiary registration, application submission, workflow history recording |
| `scoring` | SpEL-based eligibility evaluation, routing (FAST_TRACK / FULL_FIELD_VISIT / AUTO_REJECTED) |
| `verification` | Field officer task assignment, GPS-stamped field reports |
| `review` | District officer APPROVE / RETURN / REJECT decisions, budget reservation |
| `finance` | Finance approver APPROVE / REJECT decisions, budget commitment, instalment schedule creation |
| `disbursement` | Instalment plan generation, mock treasury payment, proof-deadline tracking |
| `compliance` | Beneficiary proof submission, district officer proof verification, overdue suspension |
| `budget` | Regional budget ledger (allocated → reserved → committed → disbursed) |
| `analytics` | Scheme-level dashboards: budget utilisation, approval speed, pipeline status, alerts |
| `integration` | M2M API for treasury callbacks and beneficiary lookup (API-key protected) |
| `tracking` | Public application number lookup (no login required), rate-limited |

---

## 5. Configuration Files

| File | Purpose |
|---|---|
| `src/main/resources/application.properties` | Base config: Flyway enabled, JPA validate, multipart 5 MB, upload dir |
| `.mvn/wrapper/maven-wrapper.properties` | Maven wrapper config |

> **No `application-local.properties`, `.env`, or `.env.example` file exists in the repository.**
> Database connection settings are NOT present in any committed file — they must be supplied via environment variables or a local properties file.

---

## 6. Test Files

| File | Type |
|---|---|
| `src/test/java/com/subsidy/platform/PlatformApplicationTests.java` | Spring Boot context smoke test |

No other tests exist. No unit tests, no integration tests, no API tests.

---

## 7. Files of Note

| File | Note |
|---|---|
| `src/main/java/com/subsidy/platform/security/DemoUserSeeder.java` | Auto-seeds 5 demo users on startup when `spring.profiles.active=local` |
| `src/main/java/com/subsidy/platform/disbursement/service/DisbursementService.java` | Contains `mockTreasuryReference()` — payment is simulated, not real |
| `src/main/java/com/subsidy/platform/scoring/service/ScoringService.java` | Uses Spring Expression Language (SpEL) to evaluate rules — security-relevant |
| `src/main/resources/static/js/app.js` | 114 KB single-file SPA — no build step, no minification |

---

## 8. Missing / Absent Files

| Expected | Present? | Impact |
|---|---|---|
| `application-local.properties` (DB config) | ❌ No | Cannot start without DB config |
| `.env` / `.env.example` | ❌ No | No credential template |
| `Dockerfile` / `docker-compose.yml` | ❌ No | No containerised setup |
| API documentation (Swagger/OpenAPI) | ❌ No | No self-documenting API |
| Seed data SQL beyond roles/districts | ❌ No | No demo schemes or applications |
| Any Lombok / generated code | ❌ No | Not needed — code is explicit |
| Frontend build config (package.json, etc.) | ❌ No | No build step needed |
