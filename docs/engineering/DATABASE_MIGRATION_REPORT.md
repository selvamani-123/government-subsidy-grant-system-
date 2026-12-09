# AnudanSetu – Database Migration & Schema Evolution Report

## 1. Migration History Overview

The AnudanSetu database schema is managed via Flyway versioned migrations located in `src/main/resources/db/migration/`.

| Version | Migration Script | Description |
|---|---|---|
| V1 | `V1__create_security_and_organisation_tables.sql` | Core regions, districts, roles, users, and user roles. |
| V2 | `V2__create_scheme_and_budget_tables.sql` | Schemes, criteria, document requirements, disburse rules, regional budgets. |
| V3 | `V3__create_beneficiary_table.sql` | Initial beneficiary profile and citizen demographic table. |
| V4 | `V4__create_application_table.sql` | Scheme intake applications and initial workflow states. |
| V5 | `V5__add_land_area_to_application.sql` | Land holding telemetry for agricultural subsidy evaluation. |
| V6 | `V6__create_eligibility_assessment_tables.sql` | Automated rules engine scoring and criteria outcome logs. |
| V7 | `V7__create_verification_tables.sql` | Field officer ground verification reports and evidence attachments. |
| V8 | `V8__add_finance_review_status.sql` | Finance review states and sanction workflow markers. |
| V9 | `V9__add_finance_stage_and_installments.sql` | Disbursement installment plans and approval stages. |
| V10 | `V10__create_compliance_submission_table.sql` | Proof-of-work submissions and verification reports. |
| V11 | `V11__add_rule_description.sql` | Human-readable descriptions for eligibility rules. |
| V12 | `V12__create_application_document_table.sql` | Application document metadata and storage references. |
| **V13** | `V13__beneficiary_user_link_and_indexes.sql` | **[NEW - P0.1]** Links `beneficiary` to `app_user` and adds high-volume operational indexes. |
| **V14** | `V14__add_simulated_flag_to_installment.sql` | **[NEW - P0.3]** Adds `is_simulated` column to `disbursement_installment`. |

---

## 2. Details of Newly Implemented Migrations

### 2.1 `V13__beneficiary_user_link_and_indexes.sql`
- **Objective**: Establish referential identity between authenticated accounts and citizen profiles to eliminate IDOR and optimize query performance.
- **DDL Changes**:
  ```sql
  ALTER TABLE beneficiary
      ADD COLUMN user_id BIGINT REFERENCES app_user(id);

  CREATE UNIQUE INDEX uq_beneficiary_user_id ON beneficiary(user_id) WHERE user_id IS NOT NULL;
  CREATE INDEX idx_beneficiary_user_id ON beneficiary(user_id);
  CREATE INDEX idx_application_beneficiary_id ON application(beneficiary_id);
  CREATE INDEX idx_disbursement_payment_ref ON disbursement_installment(payment_reference);
  CREATE INDEX idx_workflow_history_app_id ON workflow_history(application_id);
  ```

### 2.2 `V14__add_simulated_flag_to_installment.sql`
- **Objective**: Segregate mock/development financial disbursements from production banking rails.
- **DDL Changes**:
  ```sql
  ALTER TABLE disbursement_installment
      ADD COLUMN is_simulated BOOLEAN DEFAULT TRUE NOT NULL;

  CREATE INDEX idx_installment_simulated ON disbursement_installment(is_simulated);
  ```

---

## 3. Database Integrity & Safety Rules
- Existing untracked file `docs/database/schema-complete.sql` was preserved in its entirety without modifications.
- All migrations are backwards-compatible and non-destructive.
