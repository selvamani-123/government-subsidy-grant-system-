# 01 · BUSINESS LOGIC ANALYSIS
**Government Subsidy & Grant Management System — AnudanSetu**
*Audit Pass 1 · Generated: 2026-11-16*

---

## 1. What This Application Does

AnudanSetu is a **Government Subsidy & Grant Disbursement Tracking System** designed for the state of Maharashtra, India. It manages the complete lifecycle of subsidy applications — from citizen registration through field verification, two-level approval, budget management, instalment-based disbursement, and compliance proof collection.

The application is explicitly described in the footer as a **student project**, not an official government system.

---

## 2. Intended Users (Roles)

Five roles are defined in the database (`V1` migration) and enforced by Spring Security:

| Role Code | Label | Responsibility |
|---|---|---|
| `BENEFICIARY` | Citizen / Beneficiary | Registers, submits applications, uploads documents, submits proof of work |
| `FIELD_OFFICER` | Field Officer | Conducts site visits, submits GPS-stamped field reports |
| `DISTRICT_OFFICER` | District Officer | Reviews field reports, approves / returns / rejects applications, verifies compliance proofs |
| `FINANCE_APPROVER` | Finance Approver | Makes final financial sanction, releases instalment payments |
| `ADMINISTRATOR` | State Administrator | Configures schemes, sets eligibility rules, allocates budgets, views analytics |

---

## 3. Core Business Process (Application Lifecycle)

The application lifecycle is encoded as a state machine with these states:

```
DRAFT → SUBMITTED → ELIGIBILITY_SCORED → FIELD_VERIFICATION → DISTRICT_REVIEW
                                                                    ↓
                                              FINANCE_REVIEW ← APPROVED (budget)
                                                    ↓
                                              APPROVED → (Instalments: PLANNED → READY → PAID)
                                                    ↓
                                              ON_HOLD (budget exhausted)
                                              RETURNED_FOR_CORRECTION
                                              REJECTED (at any stage)
```

### Step-by-Step Flow

1. **Admin configures scheme** — Creates a scheme (DRAFT), defines eligibility rules (KNOCKOUT + WEIGHTED), defines disbursement instalments, allocates budget per district, then publishes (ACTIVE).

2. **Beneficiary registered** — Field officer or beneficiary registers a citizen. National ID is SHA-256 hashed; only last 4 digits stored in plain text.

3. **Application submitted** — Beneficiary applies to a scheme. One active application per citizen per scheme is enforced by a partial unique index.

4. **Eligibility scored** — District/Admin officer triggers scoring. SpEL expressions evaluate `annualIncome`, `landAreaAcres`, `category`, `firstTime`, `amountRequested` against KNOCKOUT and WEIGHTED criteria. Routing:
   - `AUTO_REJECTED` → Application immediately rejected.
   - `FAST_TRACK` → Field visit task created with HIGH priority.
   - `FULL_FIELD_VISIT` → Field visit task created with NORMAL priority.

5. **Field verification** — Field officer claims task, visits site, submits GPS coordinates + findings. If the field report contradicts the application, this is flagged for the district officer.

6. **District review** — District officer reviews field report and decides:
   - `APPROVE` → Budget is reserved; application moves to `FINANCE_REVIEW` (or `ON_HOLD` if budget is unavailable).
   - `RETURN` → Moves to `RETURNED_FOR_CORRECTION`.
   - `REJECT` → Moves to `REJECTED`.

7. **Finance review** — Finance Approver cannot be the same person who approved at district level (separation of duties enforced). Decides:
   - `APPROVE` → Reserved budget moves to Committed; instalment schedule is created from scheme's disbursement rules; application becomes `APPROVED`.
   - `REJECT` → Reserved budget is released; application becomes `REJECTED`.

8. **Instalment disbursement** — Based on `release_condition`:
   - `ON_APPROVAL` → Instalment immediately `READY` to pay.
   - `ON_PROOF_VERIFIED` → Instalment requires beneficiary to submit proof first.
   - `ON_UTILIZATION_CERT` → Instalment requires utilisation certificate.
   Finance Approver pays each `READY` instalment via mock treasury (generates `TRSY-{date}-{uuid}` reference).

9. **Compliance** — For non-ON_APPROVAL instalments, beneficiary submits proof (`description + document_ref`). District officer verifies (VERIFIED = instalment becomes READY) or rejects. Overdue PLANNED instalments are flagged SUSPENDED by an admin-triggered endpoint.

10. **Treasury callback** — External treasury API can confirm payment success or report failure. On failure, payment is reversed (disbursed → committed, instalment reverts to READY).

11. **Public tracking** — Any citizen can track their application by number without logging in. Rate-limited to 10 requests/IP/minute.

12. **Analytics** — Admin/Finance/District can view scheme dashboards: budget utilisation per district, approval speed, pipeline status, applicant categories, instalment health, low-budget alerts.

---

## 4. Business Entities

| Entity | Description |
|---|---|
| Region | Geographic region (e.g., Maharashtra) |
| District | Sub-region (Pune, Mumbai, Nagpur, Nashik, Solapur seeded) |
| AppUser / AppRole | System users and their roles |
| Scheme | Government subsidy scheme |
| SchemeCriterion | Eligibility rules for a scheme version |
| SchemeDocReq | Required document types for a scheme |
| SchemeDisburseRule | Instalment percentages and release conditions |
| RegionalBudget | Per-district budget ledger (allocated/reserved/committed/disbursed) |
| Beneficiary | Citizen record (national ID hashed) |
| Application | Individual subsidy application |
| EligibilityAssessment | Scoring result with routing decision |
| CriterionResult | Per-criterion pass/fail/score |
| VerificationTask | Field visit assignment |
| VerificationReport | GPS-stamped field visit finding |
| ApprovalAction | District or Finance decision record |
| WorkflowHistory | Append-only audit trail of all status changes |
| DisbursementInstallment | Individual payment in the plan |
| ComplianceSubmission | Beneficiary's proof-of-work document submission |
| ApplicationDocument | Uploaded supporting documents |

---

## 5. Feature Implementation Status

| Feature | Status | Evidence |
|---|---|---|
| User authentication (JWT) | ✅ IMPLEMENTED | `AuthService.java`, `JwtConfig.java` |
| Role-based access control | ✅ IMPLEMENTED | `SecurityConfig.java` |
| Demo user seeding | ✅ IMPLEMENTED | `DemoUserSeeder.java` |
| Scheme creation & listing | ✅ IMPLEMENTED | `SchemeController`, `SchemeService` |
| Eligibility rules management | ✅ IMPLEMENTED | `RuleController`, `RuleService` |
| Scheme lifecycle (DRAFT→ACTIVE→CLOSED) | ✅ IMPLEMENTED | `SchemeLifecycleController` |
| Scheme readiness check | ✅ IMPLEMENTED | `SchemeLifecycleService` |
| Disbursement rule configuration | ✅ IMPLEMENTED | `RuleController` (via rules module) |
| District budget allocation | ✅ IMPLEMENTED | `BudgetController`, `BudgetService` |
| Beneficiary registration | ✅ IMPLEMENTED | `BeneficiaryController`, `BeneficiaryService` |
| National ID hashing (privacy) | ✅ IMPLEMENTED | SHA-256 in `BeneficiaryService` |
| Application submission | ✅ IMPLEMENTED | `ApplicationService` |
| Duplicate application prevention | ✅ IMPLEMENTED | Partial unique index in V4 |
| Eligibility scoring (SpEL) | ✅ IMPLEMENTED | `ScoringService` |
| FAST_TRACK / FULL_FIELD_VISIT routing | ✅ IMPLEMENTED | `ScoringService` + `VerificationService` |
| AUTO_REJECT on knockout failure | ✅ IMPLEMENTED | `ScoringService` |
| Field verification task creation | ✅ IMPLEMENTED | `VerificationService` |
| Field report submission (GPS) | ✅ IMPLEMENTED | `VerificationController` |
| District officer review | ✅ IMPLEMENTED | `ReviewService` |
| Budget reservation on approval | ✅ IMPLEMENTED | `ReviewService` → `BudgetService.reserve()` |
| ON_HOLD when budget exhausted | ✅ IMPLEMENTED | `ReviewService` |
| Separation of duties (Finance ≠ District) | ✅ IMPLEMENTED | `FinanceService` |
| Finance decision (approve/reject) | ✅ IMPLEMENTED | `FinanceService` |
| Budget commitment on finance approval | ✅ IMPLEMENTED | `FinanceService` → `BudgetService.commit()` |
| Instalment schedule creation | ✅ IMPLEMENTED | `DisbursementService.createSchedule()` |
| Mock treasury payment | ✅ IMPLEMENTED | `DisbursementService.pay()` with `TRSY-` prefix |
| Proof deadline tracking | ✅ IMPLEMENTED | `PROOF_DEADLINE_DAYS=30` in `DisbursementService` |
| Compliance proof submission | ✅ IMPLEMENTED | `ComplianceController`, `ComplianceService` |
| District officer proof verification | ✅ IMPLEMENTED | `ComplianceService.verify()` |
| Overdue instalment suspension | ✅ IMPLEMENTED | `ComplianceService.suspendOverdue()` |
| Treasury callback (success/failure) | ✅ IMPLEMENTED | `IntegrationController`, `IntegrationService` |
| Payment reversal on failure | ✅ IMPLEMENTED | `IntegrationService.treasuryStatus()` |
| Disbursement report (M2M) | ✅ IMPLEMENTED | `IntegrationController` GET |
| Beneficiary lookup (M2M) | ✅ IMPLEMENTED | `IntegrationController` POST |
| Public application tracking | ✅ IMPLEMENTED | `TrackingController` with rate limiting |
| Workflow history (audit trail) | ✅ IMPLEMENTED | `WorkflowHistory` with append-only trigger |
| Document upload | ✅ IMPLEMENTED | `ApplicationDocumentController` (V12 migration) |
| Scheme analytics dashboard | ✅ IMPLEMENTED | `AnalyticsService` with SQL queries |
| Email notifications | ❌ NOT IMPLEMENTED | No SMTP dependency, no email code |
| Real treasury API integration | ⚠️ PLACEHOLDER | Mock reference `TRSY-{date}-{uuid}` only |
| Payment gateway | ❌ NOT IMPLEMENTED | No payment SDK |
| Cloud document storage | ❌ NOT IMPLEMENTED | `app.upload-dir=uploads` — local filesystem only |
| SMS notifications | ❌ NOT IMPLEMENTED | No SMS provider |
| Aadhaar / government ID API | ❌ NOT IMPLEMENTED | National ID accepted as plain string, hashed locally |
| Multi-state / multi-region support | ⚠️ PARTIAL | Region table exists, but only Maharashtra seeded |
| Beneficiary self-registration portal | ⚠️ PARTIAL | BENEFICIARY role exists and can submit, but no dedicated citizen portal page confirmed |
| Admin user management UI | ⚠️ NOT VERIFIED | No user management API endpoints found |
| Password reset | ❌ NOT IMPLEMENTED | No forgot-password endpoint |

---

## 6. Geographic Scope

Seeded data covers **Maharashtra** with 5 districts:
- Pune (ID 1)
- Mumbai (ID 2)
- Nagpur (ID 3)
- Nashik (ID 4)
- Solapur (ID 5)

Field Officers and District Officers are tied to a specific district. The Administrator is state-level (no district restriction).
