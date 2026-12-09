# 07 · SECURITY AUDIT
**Government Subsidy & Grant Management System — AnudanSetu**
*Audit Pass 1 · Static Analysis Only · Generated: 2026-11-16*

> [!IMPORTANT]
> This is a **static code analysis only**. No exploitation attempts were made against any live system. All findings are based on source code inspection.

---

## 1. Authentication

| Check | Status | Notes |
|---|---|---|
| Password hashing | ✅ PASS | BCrypt via `PasswordEncoder` in `JwtConfig.java` |
| Username enumeration prevention | ✅ PASS | `AuthService`: same error message for missing user and wrong password |
| JWT algorithm | ✅ PASS | HS256 (HMAC-SHA256) with Nimbus JOSE JWT |
| JWT secret minimum length | ✅ PASS | 32-char minimum enforced in `JwtConfig` constructor |
| JWT token expiry | ✅ PASS | 8 hours, enforced by `JwtDecoder` |
| Stateless sessions | ✅ PASS | `SessionCreationPolicy.STATELESS`, no server session |
| Token storage (frontend) | ⚠️ MEDIUM | `sessionStorage` is accessible to JS. `httpOnly` cookies would be more secure, but sessionStorage is acceptable for a demo SPA |
| No token refresh endpoint | ⚠️ LOW | User is signed out on 401 — no silent refresh |
| No login attempt throttling (backend) | ⚠️ MEDIUM | `POST /api/auth/login` has no rate limiting. An attacker could brute-force passwords |
| Password complexity enforcement | ⚠️ LOW | No password complexity rules at registration — only BCrypt storage |

---

## 2. Authorization

| Check | Status | Notes |
|---|---|---|
| Role-based endpoint protection | ✅ PASS | `SecurityConfig.java` maps every endpoint to required roles |
| District-scoping for officers | ✅ PASS | `CurrentUser.checkDistrict()` called in all relevant services |
| Separation of duties (Finance ≠ District) | ✅ PASS | `FinanceService` checks if the calling user previously approved at district level |
| Integration endpoints — API-key protection | ✅ PASS | Constant-time comparison with `MessageDigest.isEqual()` |
| Application isolation between districts | ✅ PASS | District-bound users filtered in all list and detail operations |

### Critical Authorization Questions Answered

| Question | Finding |
|---|---|
| Can an ordinary user access admin functionality? | **No** — `POST /api/schemes/**` requires ADMIN. `GET` endpoints require any JWT. |
| Can users access another user's application? | **Partial** — Any authenticated user can call `GET /api/applications/{id}` but `checkDistrict()` is called in `findById()`. State-level users (ADMINISTRATOR) see all. District officers cannot see other districts. However, **beneficiaries** can call `GET /api/applications` and see ALL applications in their district (no beneficiary-to-application isolation). |
| Can application status be modified without authorization? | **No** — Every status-transition endpoint requires specific roles and the application to be in the correct state. |
| Can uploaded documents be accessed without permissions? | **NOT VERIFIED** — `ApplicationDocumentController` exists (V12) but the actual file serving implementation could not be fully inspected. The `storage_key` column suggests local filesystem storage. Access controls on file serving are not visible. |
| Are sensitive user details exposed through APIs? | **Partial** — `GET /api/beneficiaries` returns full beneficiary records including phone, email, annual_income. National ID is hashed and masked. Any authenticated user (including BENEFICIARY role) can list all beneficiaries. |
| Are secrets hardcoded? | **No** — All secrets use `@Value` with safe development defaults, clearly documented as dev-only. |
| Is authentication actually enforced by the backend? | **Yes** — Spring Security filter runs before controllers. The `@Profile("local")` on `DemoUserSeeder` ensures it won't run in production. |

---

## 3. Security Findings

### CRITICAL

None identified.

---

### HIGH

**H1 — No login rate limiting**
- **Location:** `AuthController.java` → `POST /api/auth/login`
- **Impact:** An attacker can attempt thousands of password guesses per minute. BCrypt is slow (by design), but no throttling exists.
- **Remediation:** Add rate limiting (Spring Security's `BruteForceProtection`, or a filter with per-IP attempt counting similar to `TrackingController`).

**H2 — Beneficiary data exposed to all authenticated users**
- **Location:** `BeneficiaryController` → `GET /api/beneficiaries`, `GET /api/beneficiaries/{id}`
- **Impact:** A BENEFICIARY-role user can list all other beneficiaries including their phone, email, and annual income.
- **Remediation:** Add district-scoping and role-based filtering. BENEFICIARY role should only see their own record.

**H3 — Mock treasury payment in production would be a critical bug**
- **Location:** `DisbursementService.java` → `mockTreasuryReference()`, line ~90
- **Impact:** `TRSY-{date}-{uuid}` references are locally generated and have no connection to any real treasury. If deployed to production without replacing this, money would be recorded as disbursed but never actually transferred.
- **Remediation:** Replace `mockTreasuryReference()` with a real treasury API call before production use.

---

### MEDIUM

**M1 — SpEL injection risk in eligibility rule evaluation**
- **Location:** `ScoringService.java` → `evalBoolean()` / `evalFraction()`
- **Impact:** Eligibility rules are SpEL expressions stored in the database (`scheme_criterion.rule_expression`). If an attacker with ADMIN role (or through SQL injection) can modify rule expressions, they could potentially execute arbitrary Java code via SpEL.
- **Mitigation (partial):** `SimpleEvaluationContext.forReadOnlyDataBinding()` is used, which restricts the evaluation context significantly. Full method invocation and type access are blocked. This is an appropriate mitigation, but the risk is not zero.
- **Remediation:** Validate rule expressions against a whitelist of operators and variables before saving. Consider using a custom restricted expression evaluator.

**M2 — No CORS configuration**
- **Location:** `SecurityConfig.java`
- **Impact:** No `CorsConfigurationSource` is defined. Spring Boot may apply permissive defaults. If the API is ever called from a different origin (e.g., a separate frontend), CORS behaviour may be unexpected.
- **Remediation:** Explicitly configure allowed origins in `SecurityConfig`.

**M3 — Integration API key transmitted in HTTP header without enforcement of HTTPS**
- **Location:** `IntegrationController.java`
- **Impact:** `X-API-Key` header is transmitted in plaintext if HTTPS is not enforced at the reverse proxy or application level.
- **Remediation:** Enforce HTTPS in production.

**M4 — Document storage path not validated**
- **Location:** `ApplicationDocumentController` (file serving)
- **Impact:** If `storage_key` can be manipulated to include `../` path traversal sequences, an attacker could potentially read arbitrary files from the server.
- **Status:** NOT FULLY VERIFIED — requires inspection of the file serving implementation.

**M5 — `compliance_submission.document_ref` stores an unvalidated string**
- **Location:** `ComplianceService.java`
- **Impact:** The `documentRef` field is free text. No URL or file reference validation. A beneficiary could submit any string as "proof".
- **Remediation:** Require `documentRef` to reference an actual `application_document.storage_key` and validate the reference exists.

---

### LOW

**L1 — `workflow_history.changed_by` nullable — some entries may have null user**
- **Location:** `WorkflowService.java`
- **Impact:** Some workflow history entries record `null` as the responsible user. Reduces auditability.

**L2 — No `Content-Security-Policy` headers**
- **Location:** `SecurityConfig.java`
- **Impact:** No CSP headers set. The app uses `innerHTML`, making CSP valuable.

**L3 — CSRF disabled**
- **Location:** `SecurityConfig.java` → `csrf(AbstractHttpConfigurer::disable)`
- **Status:** Acceptable for a stateless JWT API. Correctly justified in comment: "token-based API, no cookies".

**L4 — No security headers (X-Frame-Options, X-Content-Type-Options, etc.)**
- **Location:** `SecurityConfig.java`
- **Impact:** Default Spring Security headers may be present, but not explicitly configured.

---

### INFORMATIONAL

**I1 — Default JWT secret is committed to source code**
- The default value `dev-only-secret-change-me-in-production-0123456789` is visible in source. This is explicitly labelled as dev-only. In production, the `APP_JWT_SECRET` environment variable must be set.

**I2 — Integration API key default is committed to source code**
- Same as above — `dev-integration-key-change-me` is a visible default.

**I3 — `spring.profiles.active=local` committed**
- This activates `DemoUserSeeder` automatically. In production, this profile must not be active.

**I4 — Application is explicitly marked as a student project**
- Footer: "a student project built with Java 26, Spring Boot 4 and PostgreSQL. Not affiliated with any Government department."
