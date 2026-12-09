# 02 · SYSTEM ARCHITECTURE
**Government Subsidy & Grant Management System — AnudanSetu**
*Audit Pass 1 · Generated: 2026-11-16*

---

## 1. Architecture Overview

AnudanSetu is a **monolithic Spring Boot application** that serves both the REST API and the frontend from a single process.

```
┌──────────────────────────────────────────────────────────────────┐
│                     Browser (Any device)                         │
│  Vanilla JS SPA (app.js)   |  Public Tracking (no login)         │
└──────────────┬─────────────┴────────────────┬────────────────────┘
               │  HTTPS / HTTP                │
┌──────────────▼──────────────────────────────▼────────────────────┐
│                  Spring Boot 4.1.2 (Embedded Tomcat)             │
│  ┌─────────────────────────────────────────────────────────────┐ │
│  │  Spring Security (Stateless JWT)                            │ │
│  │  - Public: /api/auth/login, /api/public/track, /static/**   │ │
│  │  - API-Key: /api/integration/**                             │ │
│  │  - JWT-protected: all /api/** not listed above              │ │
│  └─────────────────────────────────────────────────────────────┘ │
│                                                                    │
│  REST Controllers → Services → JPA Repositories / JdbcTemplate    │
│                                                                    │
│  ┌──────────────────────────────────────────────────────────┐     │
│  │  Flyway Database Migrations (12 migrations, V1 → V12)    │     │
│  └──────────────────────────────────────────────────────────┘     │
└───────────────────────────────────────┬──────────────────────────┘
                                        │ JDBC
                               ┌────────▼────────┐
                               │   PostgreSQL DB  │
                               └─────────────────┘
```

---

## 2. Architecture Layers

### 2.1 Frontend Layer (Static SPA)

- Served by Spring Boot's static resource handler from `src/main/resources/static/`
- Single HTML page (`index.html`) loads one CSS and one JS file
- JavaScript is vanilla (no framework), ~114 KB, uncompressed
- Renders views by replacing `innerHTML` of `#view` div
- Communicates with the backend exclusively via `fetch()` REST calls
- Session stored in `sessionStorage` (token + user object)
- No build step — no transpilation, bundling, or minification

**Key JavaScript design:**
```js
const S = { token, user, schemes, beneficiaries, notifs }  // Global state object
async function api(path, {method, body}) { ... }            // All HTTP calls
function go(view, params) { ... }                           // SPA navigation
```

### 2.2 Security Layer

- **Spring Security** configured in `SecurityConfig.java`
- **Stateless sessions** (no server-side session, no cookies)
- **JWT authentication** using HMAC-SHA256 (HS256)
- JWT contains claims: `uid`, `name`, `roles[]`, `districtId` (optional), `issuer`, `subject`, `exp`
- Token lifespan: **8 hours**
- JWT secret: `app.jwt.secret` property (default: `dev-only-secret-change-me-in-production-0123456789`)
- Role extraction: `roles` claim → `ROLE_` prefix (Spring convention)
- `CurrentUser` component reads JWT from `SecurityContextHolder` for every request
- District-scoping enforced: district-bound users can only act on their own district's data

### 2.3 Controller Layer

All controllers are `@RestController` (JSON responses). No view controllers.

| Controller | Base Path |
|---|---|
| `AuthController` | `/api/auth` |
| `BeneficiaryController` | `/api/beneficiaries` |
| `ApplicationController` | `/api/applications` |
| `ApplicationDocumentController` | `/api/applications/{id}/documents` |
| `ScoringController` | `/api/applications` |
| `VerificationController` | `/api/verification` and `/api/applications` |
| `ReviewController` | `/api/applications` |
| `FinanceController` | `/api/applications` |
| `DisbursementController` | `/api/installments` |
| `ComplianceController` | `/api/installments` and `/api/compliance` |
| `SchemeController` | `/api/schemes` |
| `RuleController` | `/api/schemes` |
| `SchemeLifecycleController` | `/api/schemes` |
| `BudgetController` | `/api/schemes` |
| `AnalyticsController` | `/api/analytics` |
| `IntegrationController` | `/api/integration` |
| `TrackingController` | `/api/public/track` |

### 2.4 Service Layer

Services handle all business logic. They use:
- `JdbcTemplate` for performance-critical queries and locking (`SELECT ... FOR UPDATE`)
- Spring Data JPA repositories for simple entity operations
- Cross-service calls (e.g., `ScoringService` → `VerificationService` → `WorkflowService`)

### 2.5 Data Access Layer

Mixed approach:
- **JPA / Spring Data**: Entity-mapped repositories for simple CRUD
- **JdbcTemplate**: Used extensively for complex queries, analytics SQL, and pessimistic locking

### 2.6 Database Layer

PostgreSQL accessed via JDBC. Flyway manages schema evolution (12 migrations). Schema ownership is Flyway; Hibernate is configured to `validate` only (not modify).

---

## 3. Full Request Flow Example

**Example: District Officer approves an application**

```
Browser (app.js)
  └─► fetch POST /api/applications/42/review
       └─► Spring Security filter
              └─► JWT validated → roles extracted → ROLE_DISTRICT_OFFICER present ✓
                   └─► ReviewController.decide(42, {decision:"APPROVE", comment:"..."})
                        └─► ReviewService.decide(42, request)
                             ├─► ApplicationRepository.findById(42) → Application entity
                             ├─► CurrentUser.checkDistrict(app.districtId) → OK
                             ├─► Validates status = DISTRICT_REVIEW
                             ├─► BudgetService.reserve(schemeId, districtId, amount)
                             │    └─► JdbcTemplate SELECT FOR UPDATE regional_budget
                             │    └─► UPDATE regional_budget SET reserved = reserved + amount
                             ├─► ApprovalActionRepository.save(action)
                             ├─► ApplicationRepository.save(app) with status=FINANCE_REVIEW
                             ├─► WorkflowService.record(id, DISTRICT_REVIEW, FINANCE_REVIEW, ...)
                             └─► Returns ReviewResponse JSON
  └─► 201 Created: {id, applicationId, stage, decision, comment, newStatus, decidedAt}
```

---

## 4. Architecture Diagram (Mermaid)

```mermaid
flowchart TD
    Browser["Browser\n(Vanilla JS SPA)"]
    Auth["POST /api/auth/login"]
    Public["POST /api/public/track\n(No auth, rate-limited)"]
    Integration["POST|GET /api/integration/**\n(API-Key protected)"]
    API["JWT-protected REST APIs\n/api/**"]

    Browser --> Auth
    Browser --> Public
    Browser --> API

    ExternalSystem["External Treasury System"] --> Integration

    subgraph SpringBoot["Spring Boot 4.1.2 (Monolith)"]
        Security["Spring Security\nJWT Filter"]
        Controllers["REST Controllers\n14 modules"]
        Services["Service Layer\nBusiness Logic"]
        JPA["JPA Repositories"]
        JDBC["JdbcTemplate\n(complex queries + locks)"]
        Flyway["Flyway Migrations\nV1-V12"]
    end

    Auth --> Security
    Public --> Security
    API --> Security
    Integration --> Security
    Security --> Controllers
    Controllers --> Services
    Services --> JPA
    Services --> JDBC
    JPA --> DB[("PostgreSQL")]
    JDBC --> DB
    Flyway --> DB
```

---

## 5. Authentication Architecture

```mermaid
sequenceDiagram
    Browser->>+AuthController: POST /api/auth/login {username, password}
    AuthController->>+AuthService: login(request)
    AuthService->>PostgreSQL: SELECT app_user WHERE username=?
    PostgreSQL-->>AuthService: user row
    AuthService->>AuthService: BCrypt.matches(password, hash)
    AuthService->>PostgreSQL: SELECT roles for user
    PostgreSQL-->>AuthService: ["DISTRICT_OFFICER"]
    AuthService->>JwtEncoder: encode(claims: uid, name, roles, districtId, exp)
    JwtEncoder-->>AuthService: JWT token (HS256)
    AuthService-->>AuthController: LoginResponse
    AuthController-->>-Browser: {token, expiresAt, userId, roles, ...}
    Note over Browser: Stored in sessionStorage
    Browser->>+API: Any /api/** request with Authorization: Bearer {token}
    API->>JwtDecoder: validate + decode token
    JwtDecoder-->>SecurityContext: JwtAuthenticationToken(uid, roles, districtId)
    API->>CurrentUser: id(), districtId(), hasRole()
```

---

## 6. Budget State Machine

```mermaid
stateDiagram-v2
    [*] --> Allocated : Admin allocates to district
    Allocated --> Reserved : District approves application
    Reserved --> Allocated : Application rejected (release)
    Reserved --> Committed : Finance approves
    Committed --> Disbursed : Instalment paid
    Disbursed --> Committed : Treasury reports payment failure (reversal)
```

---

## 7. Entry Points

| Entry Point | File | Purpose |
|---|---|---|
| Spring Boot main | `PlatformApplication.java` | Application bootstrap |
| Database bootstrap | `V1__...sql` through `V12__...sql` | Schema creation via Flyway |
| Demo data | `DemoUserSeeder.java` | Seeds users (local profile only) |
| Frontend | `/` → `index.html` | Loads SPA shell |
| Frontend JS | `/js/app.js` | All UI logic |

---

## 8. Missing Architectural Components

| Gap | Assessment |
|---|---|
| No application profile config file (e.g., `application-local.properties`) | Database cannot connect without one |
| No CORS configuration | Could be an issue if frontend is served from a different origin |
| No global exception handler (`@ControllerAdvice`) found | Spring Boot's default error handling is used |
| No rate limiting beyond TrackingController | No general API rate limiting |
| No caching layer | Analytics SQL runs on every request |
| No async/messaging | All operations are synchronous |
| No health check / actuator endpoints | No `/actuator` dependency found |
