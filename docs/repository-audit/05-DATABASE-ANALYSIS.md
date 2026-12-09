# 05 · DATABASE ANALYSIS
**Government Subsidy & Grant Management System — AnudanSetu**
*Audit Pass 1 · Generated: 2026-11-16*

---

## 1. Database Technology

| Property | Value |
|---|---|
| Database | **PostgreSQL** |
| Migration tool | **Flyway** (12 migrations: V1–V12) |
| ORM | Hibernate via Spring Data JPA |
| Hibernate mode | `validate` only — Flyway owns the schema |
| Connection | Configured via `spring.datasource.*` properties (NOT committed to repo) |

---

## 2. Complete Table Inventory

### `region` (V1)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| name | VARCHAR(100) | NOT NULL, UNIQUE |
| created_at | TIMESTAMPTZ | NOT NULL DEFAULT now() |

**Seed data:** Maharashtra

---

### `district` (V1)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| region_id | BIGINT | NOT NULL FK → region.id |
| name | VARCHAR(100) | NOT NULL |
| created_at | TIMESTAMPTZ | NOT NULL DEFAULT now() |
| — | — | UNIQUE (region_id, name) |

**Seed data:** Pune, Mumbai, Nagpur, Nashik, Solapur (all in Maharashtra)

---

### `app_role` (V1)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| code | VARCHAR(30) | NOT NULL UNIQUE |
| description | VARCHAR(200) | NOT NULL |

**Seed data:** BENEFICIARY, FIELD_OFFICER, DISTRICT_OFFICER, FINANCE_APPROVER, ADMINISTRATOR

---

### `app_user` (V1)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| username | VARCHAR(60) | NOT NULL UNIQUE |
| password_hash | VARCHAR(100) | NOT NULL (BCrypt) |
| full_name | VARCHAR(120) | NOT NULL |
| email | VARCHAR(150) | NOT NULL UNIQUE |
| district_id | BIGINT | REFERENCES district(id), nullable |
| active | BOOLEAN | NOT NULL DEFAULT TRUE |
| created_at | TIMESTAMPTZ | NOT NULL DEFAULT now() |

**Notes:** `district_id` is null for state-level users (ADMINISTRATOR).

---

### `user_role` (V1)

| Column | Type | Constraints |
|---|---|---|
| user_id | BIGINT | NOT NULL FK → app_user(id) |
| role_id | BIGINT | NOT NULL FK → app_role(id) |
| — | — | PRIMARY KEY (user_id, role_id) |

---

### `scheme` (V2)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| code | VARCHAR(40) | NOT NULL UNIQUE |
| name | VARCHAR(150) | NOT NULL |
| description | VARCHAR(500) | — |
| current_version | INT | NOT NULL DEFAULT 1 |
| status | VARCHAR(20) | CHECK IN ('DRAFT','ACTIVE','CLOSED') |
| total_budget | NUMERIC(14,2) | NOT NULL DEFAULT 0 |
| min_grant_amount | NUMERIC(14,2) | NOT NULL |
| max_grant_amount | NUMERIC(14,2) | NOT NULL |
| start_date | DATE | NOT NULL |
| end_date | DATE | NOT NULL |
| created_at | TIMESTAMPTZ | NOT NULL DEFAULT now() |

---

### `scheme_criterion` (V2, V11)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| scheme_id | BIGINT | NOT NULL FK → scheme(id) |
| scheme_version | INT | NOT NULL |
| name | VARCHAR(100) | NOT NULL |
| criterion_type | VARCHAR(10) | CHECK IN ('KNOCKOUT','WEIGHTED') |
| rule_expression | VARCHAR(500) | NOT NULL (SpEL expression) |
| max_points | INT | NOT NULL if WEIGHTED, NULL if KNOCKOUT |
| description | VARCHAR(300) | Added in V11 |

---

### `scheme_doc_req` (V2)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| scheme_id | BIGINT | NOT NULL FK → scheme(id) |
| scheme_version | INT | NOT NULL |
| document_type | VARCHAR(60) | NOT NULL |
| mandatory | BOOLEAN | NOT NULL DEFAULT TRUE |
| — | — | UNIQUE (scheme_id, scheme_version, document_type) |

---

### `scheme_disburse_rule` (V2)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| scheme_id | BIGINT | NOT NULL FK → scheme(id) |
| scheme_version | INT | NOT NULL |
| installment_no | INT | NOT NULL |
| percentage | NUMERIC(5,2) | CHECK > 0 AND <= 100 |
| release_condition | VARCHAR(30) | CHECK IN ('ON_APPROVAL','ON_PROOF_VERIFIED','ON_UTILIZATION_CERT') |
| — | — | UNIQUE (scheme_id, scheme_version, installment_no) |

---

### `regional_budget` (V2)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| scheme_id | BIGINT | NOT NULL FK → scheme(id) |
| district_id | BIGINT | NOT NULL FK → district(id) |
| allocated | NUMERIC(14,2) | NOT NULL DEFAULT 0 |
| reserved | NUMERIC(14,2) | NOT NULL DEFAULT 0 |
| committed | NUMERIC(14,2) | NOT NULL DEFAULT 0 |
| disbursed | NUMERIC(14,2) | NOT NULL DEFAULT 0 |
| updated_at | TIMESTAMPTZ | NOT NULL DEFAULT now() |
| — | — | UNIQUE (scheme_id, district_id) |
| — | — | CHECK reserved+committed+disbursed <= allocated |

**Notes:** This is the most critical ledger table. Budget flows: allocated → reserved → committed → disbursed.

---

### `beneficiary` (V3)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| full_name | VARCHAR(150) | NOT NULL |
| date_of_birth | DATE | NOT NULL |
| gender | VARCHAR(10) | CHECK IN ('MALE','FEMALE','OTHER') |
| phone | VARCHAR(15) | NOT NULL |
| email | VARCHAR(150) | nullable |
| national_id_hash | VARCHAR(64) | NOT NULL UNIQUE (SHA-256) |
| national_id_last4 | VARCHAR(4) | NOT NULL |
| address_line | VARCHAR(255) | NOT NULL |
| district_id | BIGINT | NOT NULL FK → district(id) |
| category | VARCHAR(20) | NOT NULL |
| annual_income | NUMERIC(14,2) | NOT NULL |
| created_at | TIMESTAMPTZ | NOT NULL DEFAULT now() |
| updated_at | TIMESTAMPTZ | NOT NULL DEFAULT now() |

**Index:** `idx_beneficiary_district` on `district_id`

---

### `application` (V4, V5, V8)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| application_number | VARCHAR(30) | NOT NULL UNIQUE |
| beneficiary_id | BIGINT | NOT NULL FK → beneficiary(id) |
| scheme_id | BIGINT | NOT NULL FK → scheme(id) |
| scheme_version | INT | NOT NULL |
| district_id | BIGINT | NOT NULL FK → district(id) |
| status | VARCHAR(30) | CHECK IN ('DRAFT','SUBMITTED','ELIGIBILITY_SCORED','FIELD_VERIFICATION','DISTRICT_REVIEW','FINANCE_REVIEW','APPROVED','RETURNED_FOR_CORRECTION','ON_HOLD','REJECTED') |
| amount_requested | NUMERIC(14,2) | NOT NULL CHECK > 0 |
| submitted_at | TIMESTAMPTZ | nullable |
| created_at | TIMESTAMPTZ | NOT NULL DEFAULT now() |
| updated_at | TIMESTAMPTZ | NOT NULL DEFAULT now() |
| land_area_acres | NUMERIC(8,2) | nullable, CHECK >= 0 (added V5) |

**Indexes:**
- `uq_one_active_application` UNIQUE on (beneficiary_id, scheme_id) WHERE status <> 'REJECTED'
- `idx_application_district` on district_id
- `idx_application_status` on status

---

### `eligibility_assessment` (V6)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| application_id | BIGINT | NOT NULL FK → application(id) |
| scheme_version | INT | NOT NULL |
| knockout_passed | BOOLEAN | NOT NULL |
| total_score | NUMERIC(5,2) | CHECK 0–100 |
| routing | VARCHAR(20) | CHECK IN ('FAST_TRACK','FULL_FIELD_VISIT','AUTO_REJECTED') |
| assessed_at | TIMESTAMPTZ | NOT NULL DEFAULT now() |

---

### `criterion_result` (V6)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| assessment_id | BIGINT | NOT NULL FK → eligibility_assessment(id) |
| criterion_id | BIGINT | NOT NULL FK → scheme_criterion(id) |
| criterion_name | VARCHAR(100) | NOT NULL |
| criterion_type | VARCHAR(10) | NOT NULL |
| passed | BOOLEAN | nullable |
| points_earned | NUMERIC(5,2) | nullable |
| max_points | INT | nullable |
| detail | VARCHAR(255) | nullable |

---

### `verification_task` (V7)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| application_id | BIGINT | NOT NULL FK → application(id) |
| district_id | BIGINT | NOT NULL FK → district(id) |
| officer_id | BIGINT | nullable |
| priority | VARCHAR(10) | CHECK IN ('NORMAL','HIGH') |
| status | VARCHAR(10) | CHECK IN ('PENDING','COMPLETED','CANCELLED') |
| due_date | DATE | NOT NULL |
| created_at | TIMESTAMPTZ | NOT NULL DEFAULT now() |
| completed_at | TIMESTAMPTZ | nullable |

**Index:** `uq_one_open_task_per_application` UNIQUE on application_id WHERE status='PENDING'

---

### `verification_report` (V7)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| task_id | BIGINT | NOT NULL UNIQUE FK → verification_task(id) |
| application_id | BIGINT | NOT NULL FK → application(id) |
| officer_id | BIGINT | nullable |
| gps_latitude | NUMERIC(9,6) | CHECK -90 to 90 |
| gps_longitude | NUMERIC(9,6) | CHECK -180 to 180 |
| verified_land_acres | NUMERIC(8,2) | nullable |
| findings | VARCHAR(1000) | NOT NULL |
| contradicts_claim | BOOLEAN | NOT NULL |
| submitted_at | TIMESTAMPTZ | NOT NULL DEFAULT now() |

---

### `approval_action` (V7, V9)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| application_id | BIGINT | NOT NULL FK → application(id) |
| officer_id | BIGINT | nullable |
| decision | VARCHAR(10) | CHECK IN ('APPROVE','RETURN','REJECT') |
| comment | VARCHAR(500) | NOT NULL |
| decided_at | TIMESTAMPTZ | NOT NULL DEFAULT now() |
| stage | VARCHAR(10) | CHECK IN ('DISTRICT','FINANCE') — added V9 |

---

### `workflow_history` (V7)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| application_id | BIGINT | NOT NULL FK → application(id) |
| from_status | VARCHAR(30) | nullable |
| to_status | VARCHAR(30) | NOT NULL |
| changed_by | BIGINT | nullable |
| comment | VARCHAR(500) | nullable |
| changed_at | TIMESTAMPTZ | NOT NULL DEFAULT now() |

**Trigger:** `trg_workflow_history_append_only` — BEFORE UPDATE OR DELETE → raises exception. This table is immutable.

---

### `disbursement_installment` (V9)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| application_id | BIGINT | NOT NULL FK → application(id) |
| installment_no | INT | NOT NULL UNIQUE per application |
| percentage | NUMERIC(5,2) | CHECK > 0 <= 100 |
| amount | NUMERIC(14,2) | CHECK > 0 |
| release_condition | VARCHAR(30) | CHECK IN ('ON_APPROVAL','ON_PROOF_VERIFIED','ON_UTILIZATION_CERT') |
| status | VARCHAR(20) | CHECK IN ('PLANNED','READY','PAID','SUSPENDED','CANCELLED') |
| due_date | DATE | nullable |
| paid_at | TIMESTAMPTZ | nullable |
| payment_reference | VARCHAR(60) | nullable |
| created_at | TIMESTAMPTZ | NOT NULL DEFAULT now() |
| updated_at | TIMESTAMPTZ | NOT NULL DEFAULT now() |

---

### `compliance_submission` (V10)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| installment_id | BIGINT | NOT NULL FK → disbursement_installment(id) |
| application_id | BIGINT | NOT NULL FK → application(id) |
| description | VARCHAR(1000) | NOT NULL |
| document_ref | VARCHAR(255) | NOT NULL (text string, not file path) |
| status | VARCHAR(20) | CHECK IN ('SUBMITTED','VERIFIED','REJECTED') |
| submitted_at | TIMESTAMPTZ | NOT NULL DEFAULT now() |
| reviewed_by | BIGINT | nullable |
| review_comment | VARCHAR(500) | nullable |
| reviewed_at | TIMESTAMPTZ | nullable |

**Index:** `uq_one_open_submission` UNIQUE on installment_id WHERE status='SUBMITTED'

---

### `application_document` (V12)

| Column | Type | Constraints |
|---|---|---|
| id | BIGSERIAL | PK |
| application_id | BIGINT | NOT NULL FK → application(id) |
| doc_type | VARCHAR(40) | CHECK IN ('ID_PROOF','LAND_RECORD','BANK_PASSBOOK','INCOME_CERTIFICATE','CASTE_CERTIFICATE','PHOTO','PROOF_OF_WORK','UTILISATION_CERTIFICATE','OTHER') |
| original_name | VARCHAR(200) | NOT NULL |
| content_type | VARCHAR(60) | NOT NULL |
| size_bytes | BIGINT | CHECK > 0 AND <= 5242880 (5 MB) |
| sha256 | CHAR(64) | NOT NULL |
| storage_key | VARCHAR(200) | NOT NULL UNIQUE |
| uploaded_by | BIGINT | nullable |
| uploaded_at | TIMESTAMPTZ | NOT NULL DEFAULT now() |
| — | — | UNIQUE (application_id, sha256) — prevents duplicate files |

---

## 3. Entity Relationship Diagram

```mermaid
erDiagram
    region ||--o{ district : contains
    district ||--o{ app_user : "home district"
    district ||--o{ beneficiary : resides_in
    district ||--o{ application : "applied from"
    district ||--o{ regional_budget : "budget for"
    district ||--o{ verification_task : assigned_to

    app_user }o--o{ app_role : "has role (user_role)"

    scheme ||--o{ scheme_criterion : defines
    scheme ||--o{ scheme_doc_req : requires
    scheme ||--o{ scheme_disburse_rule : uses
    scheme ||--o{ regional_budget : "budget per district"
    scheme ||--o{ application : applied_for

    beneficiary ||--o{ application : applies

    application ||--o{ eligibility_assessment : scored_by
    application ||--o{ verification_task : "field visit"
    application ||--o{ verification_report : reported_in
    application ||--o{ approval_action : "decided by"
    application ||--o{ workflow_history : tracked_by
    application ||--o{ disbursement_installment : paid_via
    application ||--o{ compliance_submission : proven_by
    application ||--o{ application_document : documented_by

    eligibility_assessment ||--o{ criterion_result : produces

    verification_task ||--|| verification_report : yields

    disbursement_installment ||--o{ compliance_submission : requires_proof
```

---

## 4. Data Issues Identified

| Issue | Severity | Description |
|---|---|---|
| `officer_id` in `verification_task` and `verification_report` has no FK to `app_user` | MEDIUM | Referential integrity not enforced at DB level |
| `changed_by` in `workflow_history` has no FK to `app_user` | MEDIUM | Same — orphaned references possible |
| `reviewed_by` in `compliance_submission` has no FK | MEDIUM | Same |
| `uploaded_by` in `application_document` has no FK | MEDIUM | Same |
| `category` on `beneficiary` has no CHECK constraint in SQL | LOW | Relies on application-level validation; `SC`, `ST`, etc. not DB-enforced |
| No `updated_at` trigger on `application` | LOW | `updated_at` must be manually set in code |
| `compliance_submission.document_ref` stores a text string, not a real file path | MEDIUM | No actual document is stored; this is a placeholder |
| No cascade deletes defined | INFO | Deleting a scheme would fail if it has applications |
| Budget constraint `reserved+committed+disbursed <= allocated` could block legitimate budget adjustments | LOW | Edge case, but reducing allocation when funds are reserved will conflict |
