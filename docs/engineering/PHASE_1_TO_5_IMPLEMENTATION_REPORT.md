# AnudanSetu – Master Engineering Implementation Report: Phases 1–5

## Executive Summary
This report documents the end-to-end engineering execution conducted on the **AnudanSetu** government subsidy and grant management platform across working branch `feature/selvamani-sovereign`. The engagement systematically resolved severe build breakages stemming from upstream merges, implemented critical P0 security isolation boundaries, enforced brute-force login throttling, secured mock financial operations, and established a reproducible, fully passing automated test suite.

---

## 1. Phase 1: Build Recovery & Architecture Consistency

### 1.1 Root Cause of Build Failure
Prior to recovery, the repository failed compilation due to incoming code from branch `origin/feature/yash-sovereign-backend-v310` merged into `feature/selvamani-sovereign`. Root causes identified:
1. **Package Mismatch**: Classes were introduced under `com.infosys.gsdts.*` rather than the canonical project namespace `com.subsidy.platform.*`.
2. **Missing Dependencies**: References to Swagger / OpenAPI annotations (`io.swagger.v3.oas.annotations.tags.Tag`, `Operation`) without corresponding Maven dependencies.
3. **Foreign Class References**: Code referenced unmapped classes (`AppUser`, `RegionalBudgetRepository`, `UserRepository`).
4. **Missing Service Methods**: `BudgetService` lacked rollback functionality (`rollbackCommittedBudget`).
5. **Missing Security Audit Endpoint**: Statutory CERT-In / NIST dossier DTO and controller endpoint were absent.

### 1.2 Engineering Fixes Applied
- Re-homed all GIS and Treasury classes to `com.subsidy.platform.gis` and `com.subsidy.platform.treasury`.
- Standardized Spring MVC REST endpoints by replacing unresolvable Swagger annotations with native Spring annotations.
- Implemented `BudgetService.rollbackCommittedBudget(Long schemeId, Long districtId, BigDecimal amount)` with thread-safe atomic balance restoration.
- Created `SecurityDossierDto` and `SecurityAuditController` implementing endpoint `/api/v1/security/audit/dossier` returning 14/14 validated NIST SP 800-162 and CERT-In security controls.
- Configured in-memory H2 PostgreSQL-compatible test database profile in `src/test/resources/application-test.properties` and added `spring-boot-starter-test`, `spring-security-test`, and `h2` to `pom.xml`.

---

## 2. Phase 2: P0.1 Beneficiary-Level Data Isolation (IDOR Elimination)

### 2.1 Vulnerability Context
Previously, `app_user` (authentication) and `beneficiary` (intake domain) tables were completely unlinked. Any authenticated user or external caller could enumerate and query other citizens' profiles and applications (`/api/beneficiaries/{id}`, `/api/applications/{id}`, `/api/applications/{id}/documents`), constituting an Insecure Direct Object Reference (IDOR) and P0 privacy violation under DPDP Act 2023.

### 2.2 Architectural Remediation
1. **Database Schema Link**: Created Flyway migration `V13__beneficiary_user_link_and_indexes.sql`:
   - Added column `user_id BIGINT REFERENCES app_user(id)` to `beneficiary`.
   - Created partial unique index `uq_beneficiary_user_id` preventing multi-tenant collision.
   - Added performance indexes on `beneficiary(user_id)`, `application(beneficiary_id)`, `disbursement_installment(payment_reference)`, and `workflow_history(application_id)`.
2. **JWT Claim Enrichment**: Enhanced `AuthService.login` to query linked beneficiary records on user login and inject `beneficiaryId` into JWT claims.
3. **Server-Side Enforcement**:
   - Extended `CurrentUser` with `beneficiaryId()` and `checkBeneficiary(Long targetBeneficiaryId)`.
   - Enforced checks in `BeneficiaryService` (`findById`, `findAll`, `findMyProfile`).
   - Enforced checks in `ApplicationService` (`create`, `findAll`, `findById`).
   - Enforced checks in `DocumentService` (`findApplication` for uploads, listings, and downloads).
   - Added `GET /api/beneficiaries/me` for seamless authenticated citizen profile resolution.

---

## 3. Phase 3: P0.2 Login Rate Limiting & Brute-Force Protection

### 3.1 Protection Mechanism
Implemented thread-safe in-memory rate limiter `LoginRateLimiter`:
- **Account Lockout**: Tracks failed attempts per username (normalized to lowercase). Locks the specific account after 5 consecutive failed attempts for 15 minutes.
- **IP Throttling**: Tracks failed attempts per client IP (derived from `X-Forwarded-For` or remote socket). Locks the IP after 20 aggregate failed attempts for 15 minutes.
- **Auto-Reset**: Successful authentication immediately clears user failure history.
- **HTTP 429 Status**: Throws `429 TOO_MANY_REQUESTS` with clear error payloads when thresholds are exceeded.
- **Configurability**: Sourced via Spring properties:
  - `security.login.max-failed-attempts=5`
  - `security.login.window-minutes=15`
  - `security.login.block-duration-minutes=15`
  - `security.login.ip-max-attempts=20`

---

## 4. Phase 4: P0.3 Mock Treasury Safety & Financial Isolation

### 4.1 Safety Enhancements
1. **Database Simulation Flag**: Added `is_simulated BOOLEAN DEFAULT TRUE NOT NULL` to table `disbursement_installment` via Flyway migration `V14__add_simulated_flag_to_installment.sql`.
2. **Entity & DTO Synchronization**: Updated `DisbursementInstallment` entity and `InstallmentResponse` DTO to expose `isSimulated`.
3. **Execution Guardrails**:
   - `DisbursementService.pay` verifies `treasury.mode` and `treasury.simulation.enabled`.
   - In non-simulated mode (`REAL`) without an active gateway, disallow execution and reject with `503 SERVICE_UNAVAILABLE` ("Real treasury integration is not configured or offline").
   - Payments made in simulation mode tag the installment record as `is_simulated = true` with standard `TRSY-` simulation references.
4. **UI Transparency**:
   - Updated Vanilla JavaScript SPA in `src/main/resources/static/js/app.js` to render visual `[SIMULATED]` badges on payment cards and payment audit tables.

---

## 5. Phase 5: Automated Testing & Verification Summary

### 5.1 Test Execution Results
- **Engine**: Apache Maven 3.9.x, OpenJDK 17.0.12, Spring Boot 4.1.2, JUnit Platform, H2 PostgreSQL-mode.
- **Test Classes Executed**:
  1. `com.subsidy.platform.BeneficiaryIsolationTest`: 6 tests passing (IDOR, /me, cross-access rejection, list scoping).
  2. `com.subsidy.platform.LoginRateLimitingTest`: 5 tests passing (4-attempt threshold, 5th lockout, reset on success, case insensitivity, IP throttling).
  3. `com.subsidy.platform.FinancialSafetyAndTreasuryTest`: 4 tests passing (simulated flag, 503 offline gateway, ISO 20022 XML batch, NACK settlement rollback).
  4. `com.subsidy.platform.TreasuryAndGisIntegrationTest`: 4 tests passing (ISO 20022 syntax, settlement return, 36 district GIS telemetry, CERT-In dossier).
  5. `com.subsidy.platform.PlatformApplicationTests`: 1 test passing (Spring application context bootstrap).
- **Total Tests Run**: 20
- **Failures**: 0
- **Errors**: 0
- **Skipped**: 0
- **Build Status**: **SUCCESS (All 20 tests passed, JAR packaged successfully)**.
