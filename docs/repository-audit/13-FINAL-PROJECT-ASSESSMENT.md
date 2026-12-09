# 13 · FINAL PROJECT ASSESSMENT
**Government Subsidy & Grant Management System — AnudanSetu**
*Audit Pass 1 · Generated: 2026-11-16*

---

## 1. What Exactly Is This Application?

**AnudanSetu** (अनुदान सेतु — "Subsidy Bridge") is a full-stack Government Subsidy and Grant Disbursement Tracking System. It manages the complete lifecycle of government subsidy applications in India — from citizen registration through two-level bureaucratic approval, budget management, and instalment-based fund disbursement — all within a single Spring Boot application serving a vanilla JavaScript single-page application.

The footer explicitly identifies it as **a student project**.

---

## 2. What Problem Does It Solve?

It digitises the government subsidy disbursement process, replacing manual paper-based workflows with:
- Transparent, trackable application status
- Rules-based eligibility scoring (no manual subjectivity)
- GPS-stamped field verification
- Two-level approval (district + finance) with separation of duties
- Budget tracking at the district level
- Instalment-based disbursement with proof-of-work compliance
- An immutable audit trail of every status change

---

## 3. Who Are Its Intended Users?

| Role | Responsibility |
|---|---|
| ADMINISTRATOR | Configures schemes, rules, allocates budgets |
| FIELD_OFFICER | Site visits, field reports |
| DISTRICT_OFFICER | Reviews, approves/returns/rejects applications |
| FINANCE_APPROVER | Financial sanction and payment release |
| BENEFICIARY | Citizens applying for subsidies |
| Public (no login) | Application status tracking |

---

## 4. What Are All Implemented Modules?

| Module | Description |
|---|---|
| `security` | JWT authentication, BCrypt passwords, role-based authorization |
| `scheme` | Government scheme management |
| `rules` | SpEL-based eligibility criteria, scheme lifecycle, disbursement rules |
| `intake` | Beneficiary registration, application submission, workflow history |
| `scoring` | Automated eligibility scoring with routing (FAST_TRACK / AUTO_REJECT / FULL_FIELD_VISIT) |
| `verification` | Field officer task management and GPS-stamped reporting |
| `review` | District officer approval decisions with budget reservation |
| `finance` | Finance approver decisions, budget commitment, instalment schedule creation |
| `disbursement` | Instalment payment engine (mock treasury) |
| `compliance` | Beneficiary proof-of-work submission and officer verification |
| `budget` | 4-state regional budget ledger (allocated/reserved/committed/disbursed) |
| `analytics` | Scheme dashboards: budget utilisation, pipeline, approval speed, alerts |
| `integration` | M2M API for treasury callbacks and beneficiary lookup |
| `tracking` | Public application number lookup (rate-limited) |

---

## 5. Technology Stack

| Layer | Technology | Version |
|---|---|---|
| Language | Java | 17 (pom.xml) |
| Application framework | Spring Boot | 4.1.2 |
| Web layer | Spring MVC | — |
| Security | Spring Security + JWT (HS256) | — |
| ORM | Hibernate via Spring Data JPA | — |
| Migrations | Flyway | — |
| Database | PostgreSQL | 13+ |
| Frontend | Vanilla JavaScript SPA | ES2020+ |
| Build tool | Maven 3.9+ | — |

---

## 6. How Is the Application Architected?

Monolithic Spring Boot application:
- Backend: REST API (14 controllers, 14 services, mixed JPA + JdbcTemplate)
- Frontend: Static HTML/CSS/JS served from Spring's classpath static resources
- Database: PostgreSQL with Flyway-managed schema (12 migrations)
- Security: Stateless JWT (8-hour expiry), role + district scoping

---

## 7. How Does the Frontend Communicate With the Backend?

Via `fetch()` REST API calls from `app.js`. All calls include `Authorization: Bearer {JWT}`. The frontend is served from the same origin as the API — no CORS issues in production. Session is maintained in `sessionStorage`.

---

## 8. What Database Is Used?

**PostgreSQL** — required, not optional.

---

## 9. What Are the Main Database Entities?

16 tables: `region`, `district`, `app_role`, `app_user`, `user_role`, `scheme`, `scheme_criterion`, `scheme_doc_req`, `scheme_disburse_rule`, `regional_budget`, `beneficiary`, `application`, `eligibility_assessment`, `criterion_result`, `verification_task`, `verification_report`, `approval_action`, `workflow_history`, `disbursement_installment`, `compliance_submission`, `application_document`.

---

## 10. What Are All Available APIs?

See [04-BACKEND-API-ANALYSIS.md](./04-BACKEND-API-ANALYSIS.md) for the complete inventory. Summary:

- `POST /api/auth/login`
- `GET|POST /api/beneficiaries`, `GET /api/beneficiaries/{id}`
- `GET|POST /api/applications`, `GET /api/applications/{id}`, `GET /api/applications/{id}/history`
- `POST /api/applications/{id}/score`, `GET /api/applications/{id}/assessment`
- `POST /api/applications/{id}/review`
- `POST /api/applications/{id}/finance-decision`
- `GET /api/applications/{id}/verification-report`
- `GET|POST /api/applications/{id}/documents`
- `GET|POST /api/applications/{id}/installments`, `GET /api/applications/{id}/compliance`
- `GET /api/verification/tasks`, `POST /api/verification/tasks/{id}/report`
- `GET|POST /api/schemes`, `GET /api/schemes/{id}`, `GET /api/schemes/{id}/readiness`
- `POST /api/schemes/{id}/lifecycle`
- `GET|POST /api/schemes/{id}/rules`, `DELETE /api/schemes/{id}/rules/{ruleId}`
- `GET|POST /api/schemes/{id}/disburse-rules`
- `GET|POST /api/schemes/{id}/budget`
- `POST /api/installments/{id}/pay`, `POST /api/installments/{id}/proof`
- `POST /api/compliance/submissions/{id}/verify`, `POST /api/compliance/check-overdue`
- `GET /api/analytics/schemes/{id}`
- `POST /api/integration/treasury/payment-status`
- `GET /api/integration/schemes/{id}/disbursements`
- `POST /api/integration/beneficiaries/lookup`
- `POST /api/public/track`

---

## 11. How Does Authentication Work?

1. `POST /api/auth/login` with username + BCrypt password
2. JWT token issued (HS256, 8 hours), containing: uid, name, roles[], districtId
3. All subsequent API calls include `Authorization: Bearer {token}`
4. Spring Security validates the JWT using `JwtDecoder` on every request
5. `CurrentUser` reads claims from `SecurityContextHolder` for every service call

---

## 12. How Does Authorization Work?

Three levels:
1. **Role-based** — each endpoint requires specific roles in `SecurityConfig.java`
2. **District-based** — `CurrentUser.checkDistrict()` restricts district-bound officers to their own district's data
3. **State-based business rules** — application status must be in the correct state for each transition; separation of duties enforced in `FinanceService`

---

## 13. Which External Services Are Integrated?

| Service | Type | Status |
|---|---|---|
| PostgreSQL | Required local/hosted DB | Your own instance needed |
| Google Fonts CDN | Optional UI fonts | Degrades gracefully |
| Treasury API | Mock (placeholder) | Real integration not implemented |

**No other external services.** No SMTP, no cloud storage, no payment gateway, no SMS, no Aadhaar API.

---

## 14. Which API Keys and Credentials Are Required?

| Credential | Required to run? | Source |
|---|---|---|
| PostgreSQL connection string | **YES** | Your own PostgreSQL instance |
| `app.jwt.secret` | Dev default exists — works locally | Your own for production |
| `app.integration.api-key` | Dev default exists — works locally | Your own for production |

**No credentials are needed from the repository owner.**

---

## 15. What Must Be Obtained From the Original Owner?

| Item | Needed? | Why |
|---|---|---|
| PostgreSQL credentials | **No** — use your own | — |
| JWT secret | **No** — dev default works | — |
| API keys | **No** — no external APIs | — |
| Sample SpEL rule expressions | Recommended | Needed to test scoring engine |
| BENEFICIARY user creation process | Recommended | Demo seeder doesn't create one |
| Clarification on `compliance.document_ref` | Useful | Unclear if text reference or file reference |

---

## 16. How Can the Application Be Executed Locally?

See [08-LOCAL-SETUP-GUIDE.md](./08-LOCAL-SETUP-GUIDE.md). Summary:
1. Install Java 17+ and PostgreSQL
2. Create database `anudansetu` and a user
3. Create `src/main/resources/application-local.properties` with DB credentials
4. Run `.\mvnw.cmd spring-boot:run`
5. Open `http://localhost:8080`
6. Log in as `admin` / `Demo@1234`

---

## 17. Implementation Status Matrix

| Module | Implementation | Testing | Issues | Status |
|---|---|---|---|---|
| Authentication | Complete | None | No login rate limiting | ⚠️ |
| Scheme management | Complete | None | No validation on rule expressions | ✅ |
| Eligibility scoring | Complete | None | SpEL injection risk (mitigated) | ⚠️ |
| Beneficiary registration | Complete | None | No beneficiary demo user | ✅ |
| Application submission | Complete | None | — | ✅ |
| Field verification | Complete | None | — | ✅ |
| District review | Complete | None | — | ✅ |
| Finance approval | Complete | None | — | ✅ |
| Budget management | Complete | None | No pagination on lists | ✅ |
| Instalment disbursement | Complete (mock) | None | Mock treasury must be replaced | ⚠️ |
| Compliance proof | Partial | None | `document_ref` is unvalidated string | ⚠️ |
| Analytics | Complete | None | No caching | ✅ |
| M2M Integration | Complete | None | Dev API key in source | ✅ |
| Public tracking | Complete | None | — | ✅ |
| Email notifications | Not implemented | — | — | ❌ |
| Real treasury API | Not implemented | — | Mock only | ❌ |
| Cloud file storage | Not implemented | — | Local filesystem only | ❌ |
| User management API | Not implemented | — | No CRUD for users | ❌ |
| Password reset | Not implemented | — | — | ❌ |

---

## 18. Technical Strengths

- Clean, readable Java code with no magic frameworks
- Excellent use of PostgreSQL: DB constraints, partial unique indexes, `FOR UPDATE` locking, append-only trigger
- Well-designed state machine for the application lifecycle
- Proper security: BCrypt, stateless JWT, role + district scoping, constant-time API key comparison
- National ID hashed with SHA-256 — privacy by design
- SpEL evaluation restricted with `SimpleEvaluationContext.forReadOnlyDataBinding()`
- Modular architecture despite being a monolith

---

## 19. Technical Weaknesses

- **No test coverage** — zero unit or integration tests for business logic
- **No pagination** — all list endpoints return complete datasets
- **Mock treasury** — payments are simulated and must be replaced before production
- **No login rate limiting** — brute-force attacks possible
- **No scheduled jobs** — overdue instalment suspension must be manually triggered
- **Minimal documentation** — 3-line README, no API docs
- **No deployment infrastructure** — no Docker, no CI/CD, no production config template
- **Beneficiary data not properly scoped** — any authenticated user can list all beneficiaries

---

## 20. Recommended Next Steps

### Pass 2 — Setup and Functional Verification
1. Install PostgreSQL and configure `application-local.properties`
2. Start the application and verify all 12 Flyway migrations run successfully
3. Create a sample scheme with eligibility rules and disbursement rules
4. Walk through the complete application lifecycle from registration to payment
5. Test the public tracker

### Pass 3 — Independent Adversarial Audit
1. Test beneficiary data isolation (can a district officer see another district's beneficiaries?)
2. Test that application status transitions cannot be skipped
3. Test the FAST_TRACK vs FULL_FIELD_VISIT routing by crafting SpEL rules
4. Test file upload limits and content-type validation
5. Test the treasury callback reversal logic

### Pass 4 — Enhancement Planning
1. Add login rate limiting
2. Add server-side pagination to list endpoints
3. Add proper beneficiary data scoping
4. Write integration tests with Testcontainers
5. Consider replacing mock treasury with a real API stub
6. Add a user management API
7. Add `@ControllerAdvice` for consistent error responses

---

## 21. Execution Readiness

| Dimension | Status |
|---|---|
| Can be started locally | **YES** — with PostgreSQL + local properties file |
| Requires owner credentials | **NO** |
| Requires owner contact to run | **NO** |
| Production ready | **NO** — mock treasury, no rate limiting, no tests |
| Suitable for development study | **YES** — excellent codebase to learn from |
