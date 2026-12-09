# 04 · BACKEND API ANALYSIS
**Government Subsidy & Grant Management System — AnudanSetu**
*Audit Pass 1 · Generated: 2026-11-16*

---

## 1. API Endpoint Inventory

### Authentication

| Endpoint | Method | Purpose | Auth | Roles |
|---|---|---|---|---|
| `/api/auth/login` | POST | Login — returns JWT | Public | — |

**Input:** `{ username: string, password: string }`
**Output:** `{ token, type:"Bearer", expiresAt, userId, username, fullName, districtId, roles[] }`
**Notes:** Generic "Invalid username or password" error prevents username enumeration.

---

### Beneficiaries

| Endpoint | Method | Purpose | Auth | Roles |
|---|---|---|---|---|
| `/api/beneficiaries` | POST | Register beneficiary | JWT | FIELD, DISTRICT, ADMIN, BENEFICIARY |
| `/api/beneficiaries` | GET | List all beneficiaries | JWT | Authenticated |
| `/api/beneficiaries/{id}` | GET | Get single beneficiary | JWT | Authenticated |

**POST Input:**
```json
{
  "fullName": "string",
  "dateOfBirth": "YYYY-MM-DD",
  "gender": "MALE|FEMALE|OTHER",
  "phone": "string",
  "email": "string (optional)",
  "nationalId": "12-digit string",
  "addressLine": "string",
  "districtId": 1,
  "category": "SC|ST|OBC|GENERAL|EWS",
  "annualIncome": 150000.00
}
```
**Notes:** `nationalId` is SHA-256 hashed; only last 4 digits stored in plain text. Duplicate nationalId → 409 Conflict.

---

### Applications

| Endpoint | Method | Purpose | Auth | Roles |
|---|---|---|---|---|
| `/api/applications` | POST | Submit application | JWT | FIELD, DISTRICT, ADMIN, BENEFICIARY |
| `/api/applications` | GET | List applications | JWT | Authenticated |
| `/api/applications/{id}` | GET | Get application | JWT | Authenticated |
| `/api/applications/{id}/history` | GET | Workflow audit trail | JWT | Authenticated |
| `/api/applications/{id}/score` | POST | Trigger eligibility scoring | JWT | DISTRICT, ADMIN |
| `/api/applications/{id}/assessment` | GET | Get latest assessment | JWT | Authenticated |
| `/api/applications/{id}/review` | POST | District officer review | JWT | DISTRICT_OFFICER |
| `/api/applications/{id}/finance-decision` | POST | Finance decision | JWT | FINANCE_APPROVER |
| `/api/applications/{id}/verification-report` | GET | Get field report | JWT | Authenticated |
| `/api/applications/{id}/documents` | POST | Upload document (multipart) | JWT | FIELD, DISTRICT, ADMIN, BENEFICIARY |
| `/api/applications/{id}/documents` | GET | List uploaded documents | JWT | Authenticated |

**POST /api/applications Input:**
```json
{ "beneficiaryId": 1, "schemeId": 1, "amountRequested": 50000.00, "landAreaAcres": 2.5 }
```
**Notes:**
- Validates: scheme must be ACTIVE, scheme must not be expired, amount within scheme's min/max range
- District-scoped: district officers see only their district's applications
- One active application per citizen per scheme enforced by DB

**POST /api/applications/{id}/review Input:**
```json
{ "decision": "APPROVE|RETURN|REJECT", "comment": "string (max 500)" }
```

**POST /api/applications/{id}/finance-decision Input:**
```json
{ "decision": "APPROVE|REJECT", "comment": "string (max 400)" }
```
**Notes:** `RETURN` is rejected with 400 — Finance can only APPROVE or REJECT.

---

### Field Verification

| Endpoint | Method | Purpose | Auth | Roles |
|---|---|---|---|---|
| `/api/verification/tasks` | GET | List tasks (by status) | JWT | FIELD_OFFICER |
| `/api/verification/tasks/{id}/report` | POST | Submit field report | JWT | FIELD_OFFICER |

**POST report Input:**
```json
{
  "gpsLatitude": 18.5204,
  "gpsLongitude": 73.8567,
  "verifiedLandAcres": 2.3,
  "findings": "string (max 1000)",
  "contradictsClaim": false
}
```
**Notes:** District-scoped. If `verifiedLandAcres` differs from application `landAreaAcres`, `contradicts_claim` is set to true automatically.

---

### Schemes

| Endpoint | Method | Purpose | Auth | Roles |
|---|---|---|---|---|
| `/api/schemes` | POST | Create scheme | JWT | ADMIN |
| `/api/schemes` | GET | List schemes | JWT | Authenticated |
| `/api/schemes/{id}` | GET | Get scheme | JWT | Authenticated |
| `/api/schemes/{id}/readiness` | GET | Check if scheme can be published | JWT | Authenticated |
| `/api/schemes/{id}/lifecycle` | POST | Change scheme status | JWT | ADMIN |
| `/api/schemes/{id}/rules` | POST | Add eligibility rule | JWT | ADMIN |
| `/api/schemes/{id}/rules` | GET | List rules | JWT | Authenticated |
| `/api/schemes/{id}/rules/{ruleId}` | DELETE | Delete rule | JWT | ADMIN |
| `/api/schemes/{id}/disburse-rules` | POST | Add disbursement rule | JWT | ADMIN |
| `/api/schemes/{id}/disburse-rules` | GET | List disbursement rules | JWT | Authenticated |
| `/api/schemes/{id}/budget` | POST | Allocate budget to district | JWT | ADMIN |
| `/api/schemes/{id}/budget` | GET | List budget per district | JWT | Authenticated |

---

### Disbursement & Instalments

| Endpoint | Method | Purpose | Auth | Roles |
|---|---|---|---|---|
| `/api/applications/{id}/installments` | GET | List instalments | JWT | Authenticated |
| `/api/installments/{id}/pay` | POST | Pay an instalment | JWT | FINANCE_APPROVER |
| `/api/installments/{id}/proof` | POST | Submit compliance proof | JWT | BENEFICIARY, FIELD |

**POST /api/installments/{id}/proof Input:**
```json
{ "description": "string", "documentRef": "string (text reference)" }
```
**Notes:** `documentRef` is a text string, not a file. Actual file not stored.

---

### Compliance

| Endpoint | Method | Purpose | Auth | Roles |
|---|---|---|---|---|
| `/api/applications/{id}/compliance` | GET | List proof submissions | JWT | Authenticated |
| `/api/compliance/submissions/{id}/verify` | POST | Verify or reject proof | JWT | DISTRICT_OFFICER |
| `/api/compliance/check-overdue` | POST | Flag overdue instalments as SUSPENDED | JWT | ADMIN |

**POST /api/compliance/submissions/{id}/verify Input:**
```json
{ "accepted": true, "comment": "string" }
```

---

### Analytics

| Endpoint | Method | Purpose | Auth | Roles |
|---|---|---|---|---|
| `/api/analytics/schemes/{id}` | GET | Full scheme analytics | JWT | ADMIN, FINANCE, DISTRICT |

---

### Integration (Machine-to-Machine)

| Endpoint | Method | Purpose | Auth |
|---|---|---|---|
| `/api/integration/treasury/payment-status` | POST | Treasury confirms/reverses a payment | API-Key (`X-API-Key` header) |
| `/api/integration/schemes/{id}/disbursements` | GET | Paid disbursements for reconciliation | API-Key |
| `/api/integration/beneficiaries/lookup` | POST | Lookup if National ID is registered | API-Key |

**Notes:**
- These endpoints are `permitAll()` in Spring Security — API-key check is done in the controller
- API key configured via `app.integration.api-key` property (default: `dev-integration-key-change-me`)
- Comparison uses `MessageDigest.isEqual()` (constant-time — timing-attack resistant)

---

### Public Tracking

| Endpoint | Method | Purpose | Auth |
|---|---|---|---|
| `/api/public/track` | POST | Track application by number | None |

**Input:** `{ "applicationNumber": "string" }`
**Output:** `{ applicationNumber, status, plainEnglishStatus, schemeCode, district, instalmentProgress: { total, paid } }`
**Notes:** Rate-limited to 10 requests/IP/minute using in-memory `ConcurrentHashMap`.

---

## 2. Issues Identified

| Issue | Severity | Location |
|---|---|---|
| `GET /api/beneficiaries` returns ALL beneficiaries with no pagination | HIGH | `BeneficiaryController` |
| `GET /api/applications` returns ALL applications filtered in Java, not SQL | HIGH | `ApplicationService.findAll()` |
| No server-side search/filter on any list endpoint | MEDIUM | Multiple controllers |
| `GET /api/beneficiaries` has no authorization scoping | MEDIUM | Any authenticated user sees all beneficiaries |
| `GET /api/beneficiaries/{id}` has no district-scoping | MEDIUM | A district officer can look up any beneficiary |
| No validation on `districtId` in application submission beyond scheme active check | LOW | `ApplicationService` |
| `Category` field on beneficiary not validated on backend (`SC`, `ST`, `OBC`, etc.) | MEDIUM | `BeneficiaryService` — only DB constraint may catch it |
| `compliance/check-overdue` is manually triggered — no scheduled job | MEDIUM | Should be a cron job |
| Integration endpoints return 401 with body "Invalid or missing API key" — but status says 401 not 403 | LOW | `IntegrationController` |
| No request logging or audit of which user called which endpoint | MEDIUM | No MDC/logging integration |
| `mockTreasuryReference()` in production would generate non-real references | HIGH | `DisbursementService` — this must be replaced before production use |
| No `@ControllerAdvice` for global exception mapping | LOW | Spring Boot default error response is used |
| `WorkflowService.record()` called with `changedBy=null` in some paths | LOW | Background operations may record `null` as user |
