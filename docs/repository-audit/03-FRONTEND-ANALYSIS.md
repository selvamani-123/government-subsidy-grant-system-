# 03 · FRONTEND ANALYSIS
**Government Subsidy & Grant Management System — AnudanSetu**
*Audit Pass 1 · Generated: 2026-11-16*

---

## 1. Frontend Architecture

| Property | Value |
|---|---|
| Type | Vanilla JavaScript Single-Page Application |
| Framework | None — plain JavaScript (ES2020+) |
| File | `src/main/resources/static/js/app.js` (~114 KB, unminified) |
| HTML shell | `src/main/resources/static/index.html` |
| CSS | `src/main/resources/static/css/app.css` (~40 KB) |
| Build required | No — served directly from classpath |
| Module system | None (single script tag, global scope) |

---

## 2. Global State Object

All runtime state is stored in a module-level object `S`:

```js
const S = {
    token: null,         // JWT from login
    user: null,          // { id, username, fullName, districtId, roles[], expiresAt }
    schemes: [],         // cached from /api/schemes
    beneficiaries: new Map(), // cached from /api/beneficiaries
    notifs: [],          // in-memory notification list
}
```

---

## 3. Navigation Structure

Navigation is role-based. The `NAV` object maps role to pages:

| Role | Pages Available |
|---|---|
| `ADMINISTRATOR` | Home, Schemes, Analytics, Applications, Beneficiaries |
| `DISTRICT_OFFICER` | Home, Applications, Beneficiaries, Field Tasks |
| `FIELD_OFFICER` | Home, Field Tasks, Applications, Beneficiaries |
| `FINANCE_APPROVER` | Home, Applications, Analytics |
| `BENEFICIARY` | Home, Applications, Beneficiaries |

Navigation is performed by calling `go(viewName, params)` which replaces `#view` innerHTML.

---

## 4. Views (Pages)

| View Name | Description | Target Role | API Dependencies |
|---|---|---|---|
| `login` | Username/password login form | All | `POST /api/auth/login` |
| `home` | Role-specific dashboard | All | Various |
| `schemes` | Scheme list + create form | ADMIN | `GET /api/schemes`, `POST /api/schemes` |
| `scheme-detail` | Scheme detail with rules, budget, analytics | ADMIN/FINANCE/DISTRICT | `GET /api/schemes/{id}`, readiness, rules, budgets, analytics |
| `applications` | Application list with filters | All | `GET /api/applications`, `GET /api/beneficiaries`, `GET /api/schemes` |
| `application-detail` | Full application detail + all actions | All | `GET /api/applications/{id}` + multiple sub-endpoints |
| `new-beneficiary` | Beneficiary registration form | FIELD/DISTRICT/ADMIN/BENEFICIARY | `POST /api/beneficiaries` |
| `beneficiaries` | Beneficiary list | All | `GET /api/beneficiaries` |
| `beneficiary-detail` | Individual beneficiary + their applications | All | `GET /api/beneficiaries/{id}` |
| `new-application` | New application submission form | FIELD/DISTRICT/ADMIN/BENEFICIARY | `POST /api/applications` |
| `field-tasks` | Field officer's pending tasks | FIELD_OFFICER | `GET /api/verification/tasks` |
| `track` | Public application tracker | Public | `POST /api/public/track` |
| `analytics` | Scheme analytics dashboard | ADMIN/FINANCE/DISTRICT | `GET /api/analytics/schemes/{id}` |

---

## 5. Forms and Interactions

### Login Form
- Fields: `username`, `password`
- On submit: `POST /api/auth/login`
- On success: stores token + user in `sessionStorage`, renders dashboard
- On failure: shows error message

### New Beneficiary Form
- Fields: fullName, dateOfBirth, gender, phone, email, nationalId (12 digits), addressLine, districtId (dropdown), category, annualIncome
- Validation: client-side pattern on nationalId (`\d{12}`)
- On submit: `POST /api/beneficiaries`

### New Application Form
- Fields: beneficiaryId (search/select), schemeId (dropdown — only ACTIVE schemes), amountRequested, landAreaAcres (optional)
- On submit: `POST /api/applications`

### Field Verification Report Form
- Fields: gpsLatitude, gpsLongitude, verifiedLandAcres, findings, contradictsClaim (checkbox)
- On submit: `POST /api/verification/tasks/{id}/report`

### District Review Form
- Decision: APPROVE / RETURN / REJECT (radio/select)
- Comment (required)
- On submit: `POST /api/applications/{id}/review`

### Finance Decision Form
- Decision: APPROVE / REJECT
- Comment (required)
- On submit: `POST /api/applications/{id}/finance-decision`

### Pay Instalment
- Confirmation modal before action
- On confirm: `POST /api/installments/{id}/pay`

### Submit Proof (Compliance)
- Fields: description, documentRef (a reference string, not an actual file upload)
- On submit: `POST /api/installments/{id}/proof`

### Upload Document
- File picker (PDF/image, max 5 MB)
- docType dropdown
- On submit: `POST /api/applications/{id}/documents` (multipart)

### Public Tracker
- Field: applicationNumber
- No login required
- On submit: `POST /api/public/track`

---

## 6. Notifications (In-App)

The frontend has a bell icon notification system using an in-memory array `S.notifs`. Notifications are generated client-side based on data fetched from the API (not pushed from the server). There is no WebSocket or server-sent events implementation. Notifications are lost on page refresh.

---

## 7. Accessibility Features

The HTML includes:
- Skip-to-main-content link
- ARIA labels on interactive elements
- Font size controls (A- / A / A+) in the utility bar
- High contrast mode toggle
- `aria-current="page"` on breadcrumbs
- `role="alertdialog"` on confirmation modals
- `aria-live="polite"` on toast notifications

---

## 8. UI Components

| Component | Implementation |
|---|---|
| Tables | `table()` function generates HTML string with thead/tbody |
| KPI cards | `kpi()` function with icon, label, value, footnote |
| Cards | `card()` function |
| Toast notifications | `toast()` — auto-dismisses after 5–8 seconds |
| Confirmation modal | `confirmBox()` — returns a Promise |
| Alert boxes | `alertBox(tone, text)` |
| Breadcrumb navigation | `crumbs()` function |
| CSV export | `downloadCsv()` using Blob URL |
| Empty states | `emptyState()` |
| Loading states | Spinner HTML injected while awaiting |

---

## 9. API Client

All API calls use a central `api()` function:

```js
async function api(path, { method = 'GET', body } = {}) {
    // Adds: Content-Type: application/json, Authorization: Bearer {token}
    // Handles: 401 (auto sign-out), error message extraction
    // Returns: parsed JSON or throws Error
}
```

---

## 10. Issues Identified

| Issue | Severity | Description |
|---|---|---|
| No token refresh | MEDIUM | 8-hour JWT, no refresh. User is signed out when it expires. |
| `sessionStorage` token storage | LOW | XSS-accessible; acceptable trade-off vs. cookies for a demo app |
| No offline handling | LOW | No service worker; all API failures surface as toast errors |
| No pagination on lists | MEDIUM | `GET /api/applications` returns ALL applications, filtered client-side. At scale this will be slow. |
| No pagination on beneficiaries | MEDIUM | Same issue as above |
| Client-side filtering only | MEDIUM | No server-side search or filter parameters |
| Compliance proof is a text reference | MEDIUM | `documentRef` is a string, not a real file upload. The actual document is not stored in the system. |
| Google Fonts CDN dependency | LOW | Requires internet access; will fail in an air-gapped environment |
| No i18n beyond Devanagari wordmark | INFO | App is in English only despite having a Hindi wordmark |
| `innerHTML` used throughout | MEDIUM | All HTML is built as strings. The `esc()` function is used for user data, but this pattern requires careful auditing |
| `app.js` not minified | INFO | 114 KB uncompressed — will slow first load |
| No error boundaries | LOW | A JS exception in a view render could break the entire page |
