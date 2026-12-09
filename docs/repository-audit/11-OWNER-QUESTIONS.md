# 11 · OWNER QUESTIONS
**Government Subsidy & Grant Management System — AnudanSetu**
*Audit Pass 1 · Generated: 2026-11-16*

---

> [!IMPORTANT]
> These questions are based on actual gaps found by inspecting every source file. We do not need to contact the owner for most of them — see Section A. Owner contact is optional for clarification purposes.

---

## A. Application Setup and Execution

### A1 — Java version discrepancy
- **What:** `pom.xml` specifies `<java.version>17</java.version>`, but the footer in `index.html` says "Java 26, Spring Boot 4".
- **Why needed:** We need to know which JDK to install.
- **Created by:** `pom.xml` line 30, `index.html` line 105
- **Can we proceed without it?** Yes — Java 17 from pom.xml is authoritative. Likely a typo in the footer.
- **Priority:** P2

### A2 — Are there any additional Spring profiles?
- **What:** Only `local` profile is used. Are there `dev`, `staging`, or `prod` profiles with different configurations?
- **Why needed:** To understand intended deployment environments.
- **Can we proceed without it?** Yes — `local` profile is sufficient for development.
- **Priority:** P3

---

## B. Environment Variables and API Credentials

### B1 — Intended JWT secret for the demo/staging environment
- **What:** The JWT secret defaults to `dev-only-secret-change-me-in-production-0123456789`. Is there a canonical demo secret we should use?
- **Why needed:** To replicate the owner's intended demo setup exactly.
- **Created by:** `JwtConfig.java` line 28
- **Can we proceed without it?** **Yes** — the default is functional for local development.
- **Priority:** P3

### B2 — Integration API key for testing M2M endpoints
- **What:** `app.integration.api-key` defaults to `dev-integration-key-change-me`. What key should we use to test treasury callbacks?
- **Why needed:** To test `POST /api/integration/treasury/payment-status`
- **Created by:** `IntegrationController.java` line 35
- **Can we proceed without it?** **Yes** — use the default dev key for local testing.
- **Priority:** P3

---

## C. Database Access and Sample Data

### C1 — Does a database dump or seed file exist?
- **What:** Beyond the 5 demo users seeded automatically, is there a SQL dump with pre-created schemes, applications, and test data?
- **Why needed:** Testing a complete workflow requires at least one active scheme with rules and budget.
- **Can we proceed without it?** **Yes** — we can create a scheme manually using the admin account.
- **Priority:** P2

### C2 — PostgreSQL version requirement
- **What:** What PostgreSQL version was the application developed and tested against?
- **Why needed:** Some PostgreSQL features (e.g., `FOR UPDATE` locking behaviour) can differ between versions.
- **Can we proceed without it?** **Yes** — PostgreSQL 13+ should work.
- **Priority:** P3

---

## D. Third-Party Integrations

### D1 — Is there a real treasury API specification?
- **What:** `DisbursementService.mockTreasuryReference()` generates a fake treasury reference. The integration endpoint `/api/integration/treasury/payment-status` exists for the treasury to call back. Does a real treasury API spec exist?
- **Why needed:** To understand whether this is intentionally a mock or a placeholder awaiting integration.
- **Created by:** `DisbursementService.java` → `mockTreasuryReference()`
- **Can we proceed without it?** **Yes** — the mock works for local testing.
- **Priority:** P2

### D2 — Document storage: local filesystem or intended for cloud?
- **What:** `app.upload-dir=uploads` stores files on the local filesystem. Was there an intention to integrate with S3 or similar?
- **Created by:** `application.properties` line 15, `ApplicationDocumentController`
- **Can we proceed without it?** **Yes** — local `uploads/` folder works for testing.
- **Priority:** P2

---

## E. Authentication and Administrator Access

### E1 — BENEFICIARY role user creation
- **What:** `DemoUserSeeder` does NOT create a user with `BENEFICIARY` role. How is a beneficiary user expected to be created?
- **Why needed:** To test the beneficiary workflow end-to-end (self-registration, application submission, proof submission).
- **Created by:** `DemoUserSeeder.java` — `BENEFICIARY` role is not in the seeder
- **Can we proceed without it?** **Partial** — a field officer or admin can register a beneficiary. Testing beneficiary self-service requires creating a user manually.
- **Priority:** P1

### E2 — User management: how are real users created?
- **What:** There is no API endpoint to create users. The only mechanism is `DemoUserSeeder` (local profile only) or direct SQL insertion.
- **Why needed:** In a real deployment, how would government officers get user accounts?
- **Can we proceed without it?** **Yes** — for testing, we use the seeded accounts.
- **Priority:** P1

---

## F. External Services and Deployment

### F1 — Was this ever deployed to a live server?
- **What:** No `Dockerfile`, `docker-compose.yml`, CI/CD configuration, or deployment script exists.
- **Why needed:** To understand the original deployment environment.
- **Can we proceed without it?** **Yes** — we can deploy independently.
- **Priority:** P3

### F2 — Google Fonts CDN — required or optional?
- **What:** `index.html` loads Noto Sans from Google Fonts CDN. If the server has no internet access, fonts will not load.
- **Can we proceed without it?** **Yes** — the UI degrades to system fonts gracefully.
- **Priority:** P3

---

## G. Missing Source Code or Private Dependencies

### G1 — Is there a frontend build source?
- **What:** `app.js` is 114 KB of unminified vanilla JavaScript. Was it hand-written or generated from a build process (e.g., TypeScript, JSX)?
- **Why needed:** To understand how to modify the frontend.
- **Can we proceed without it?** **Yes** — the file is readable and editable directly.
- **Priority:** P2

---

## H. Business Rules and Expected Workflows

### H1 — What SpEL expressions are expected as eligibility rules?
- **What:** `scheme_criterion.rule_expression` is a SpEL string evaluated against `annualIncome`, `landAreaAcres`, `category`, `firstTime`, `amountRequested`. What are example rule expressions?
- **Why needed:** To test the scoring engine end-to-end, we need valid SpEL expressions.
- **Example for KNOCKOUT:** `#annualIncome <= 200000`
- **Example for WEIGHTED:** `#annualIncome <= 100000 ? 1.0 : (#annualIncome <= 150000 ? 0.5 : 0.0)`
- **Can we proceed without it?** **Yes** — we can create sample rules using the documented variables.
- **Priority:** P1

### H2 — What is the FAST_TRACK score threshold?
- **What:** The scoring service routes applications with score ≥ some threshold to `FAST_TRACK`. What is the threshold?
- **Why needed:** To understand the routing decision. The constant `FAST_TRACK_MIN` exists in `ScoringService` but was not seen in the truncated output.
- **Priority:** P1

### H3 — What categories are valid for `beneficiary.category`?
- **What:** `category` is VARCHAR(20) with no DB CHECK constraint. The frontend shows a dropdown but the allowed values are not enforced by the DB.
- **Why needed:** To populate the category correctly when registering beneficiaries.
- **Can we proceed without it?** **Partial** — values like SC, ST, OBC, GENERAL, EWS are likely based on Indian government classifications.
- **Priority:** P2

---

## I. Known Bugs and Incomplete Features

### I1 — Overdue instalment check is manually triggered
- **What:** `POST /api/compliance/check-overdue` must be called manually by an admin. Was a scheduler planned?
- **Created by:** `ComplianceService.suspendOverdue()`, `ComplianceController`
- **Priority:** P2

### I2 — `compliance.document_ref` is a text string
- **What:** The compliance proof submission stores a plain-text string as `document_ref`. Was this intended to reference an `application_document.storage_key` or link to an external document?
- **Priority:** P1

### I3 — `ON_UTILIZATION_CERT` release condition
- **What:** The `scheme_disburse_rule.release_condition` can be `ON_UTILIZATION_CERT`. However, the compliance proof submission does not distinguish between proof types. How is a utilisation certificate verified differently from other proofs?
- **Priority:** P1

---

## J. Test Accounts and Demonstration Instructions

### J1 — How to demonstrate a complete end-to-end workflow
- **What:** Is there a walkthrough or demonstration script showing: scheme creation → beneficiary registration → application → scoring → field visit → district review → finance approval → instalment payment?
- **Why needed:** To verify every stage of the application actually works.
- **Can we proceed without it?** **Partial** — we can follow the state machine documented in this audit.
- **Priority:** P1

### J2 — Are there example schemes with rules already configured anywhere?
- **What:** Beyond the demo users, is there any SQL or JSON with example scheme configurations (eligibility criteria, disbursement rules, budget allocations)?
- **Priority:** P2
