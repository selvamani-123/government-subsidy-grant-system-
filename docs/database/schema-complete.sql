-- ============================================
-- Migration: V1__create_security_and_organisation_tables.sql
-- ============================================
CREATE TABLE region (
                        id         BIGSERIAL PRIMARY KEY,
                        name       VARCHAR(100) NOT NULL UNIQUE,
                        created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE district (
                          id         BIGSERIAL PRIMARY KEY,
                          region_id  BIGINT       NOT NULL REFERENCES region (id),
                          name       VARCHAR(100) NOT NULL,
                          created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
                          CONSTRAINT uq_district_region_name UNIQUE (region_id, name)
);

CREATE TABLE app_role (
                          id          BIGSERIAL PRIMARY KEY,
                          code        VARCHAR(30)  NOT NULL UNIQUE,
                          description VARCHAR(200) NOT NULL
);

CREATE TABLE app_user (
                          id            BIGSERIAL PRIMARY KEY,
                          username      VARCHAR(60)  NOT NULL UNIQUE,
                          password_hash VARCHAR(100) NOT NULL,
                          full_name     VARCHAR(120) NOT NULL,
                          email         VARCHAR(150) NOT NULL UNIQUE,
                          district_id   BIGINT REFERENCES district (id),
                          active        BOOLEAN      NOT NULL DEFAULT TRUE,
                          created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE user_role (
                           user_id BIGINT NOT NULL REFERENCES app_user (id),
                           role_id BIGINT NOT NULL REFERENCES app_role (id),
                           PRIMARY KEY (user_id, role_id)
);

INSERT INTO app_role (code, description) VALUES
                                             ('BENEFICIARY',      'Citizen applying for a scheme'),
                                             ('FIELD_OFFICER',    'Visits the site and reports findings'),
                                             ('DISTRICT_OFFICER', 'Reviews and approves, returns or rejects'),
                                             ('FINANCE_APPROVER', 'Checks budget and releases money'),
                                             ('ADMINISTRATOR',    'Configures schemes and views analytics');

INSERT INTO region (name) VALUES ('Maharashtra');

INSERT INTO district (region_id, name) VALUES
                                           ((SELECT id FROM region WHERE name = 'Maharashtra'), 'Pune'),
                                           ((SELECT id FROM region WHERE name = 'Maharashtra'), 'Mumbai'),
                                           ((SELECT id FROM region WHERE name = 'Maharashtra'), 'Nagpur'),
                                           ((SELECT id FROM region WHERE name = 'Maharashtra'), 'Nashik'),
                                           ((SELECT id FROM region WHERE name = 'Maharashtra'), 'Solapur');

-- ============================================
-- Migration: V2__create_scheme_and_budget_tables.sql
-- ============================================
CREATE TABLE scheme (
                        id               BIGSERIAL PRIMARY KEY,
                        code             VARCHAR(40)   NOT NULL UNIQUE,
                        name             VARCHAR(150)  NOT NULL,
                        description      VARCHAR(500),
                        current_version  INT           NOT NULL DEFAULT 1,
                        status           VARCHAR(20)   NOT NULL DEFAULT 'DRAFT',
                        total_budget     NUMERIC(14,2) NOT NULL DEFAULT 0,
                        min_grant_amount NUMERIC(14,2) NOT NULL,
                        max_grant_amount NUMERIC(14,2) NOT NULL,
                        start_date       DATE          NOT NULL,
                        end_date         DATE          NOT NULL,
                        created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
                        CONSTRAINT ck_scheme_status CHECK (status IN ('DRAFT', 'ACTIVE', 'CLOSED')),
                        CONSTRAINT ck_scheme_grant_range CHECK (min_grant_amount >= 0 AND min_grant_amount <= max_grant_amount),
                        CONSTRAINT ck_scheme_dates CHECK (start_date <= end_date)
);

CREATE TABLE scheme_criterion (
                                  id              BIGSERIAL PRIMARY KEY,
                                  scheme_id       BIGINT       NOT NULL REFERENCES scheme (id),
                                  scheme_version  INT          NOT NULL,
                                  name            VARCHAR(100) NOT NULL,
                                  criterion_type  VARCHAR(10)  NOT NULL,
                                  rule_expression VARCHAR(500) NOT NULL,
                                  max_points      INT,
                                  CONSTRAINT ck_criterion_type CHECK (criterion_type IN ('KNOCKOUT', 'WEIGHTED')),
                                  CONSTRAINT ck_criterion_points CHECK (
                                      (criterion_type = 'KNOCKOUT' AND max_points IS NULL) OR
                                      (criterion_type = 'WEIGHTED' AND max_points > 0)
                                      )
);

CREATE TABLE scheme_doc_req (
                                id             BIGSERIAL PRIMARY KEY,
                                scheme_id      BIGINT      NOT NULL REFERENCES scheme (id),
                                scheme_version INT         NOT NULL,
                                document_type  VARCHAR(60) NOT NULL,
                                mandatory      BOOLEAN     NOT NULL DEFAULT TRUE,
                                CONSTRAINT uq_scheme_doc UNIQUE (scheme_id, scheme_version, document_type)
);

CREATE TABLE scheme_disburse_rule (
                                      id                BIGSERIAL PRIMARY KEY,
                                      scheme_id         BIGINT       NOT NULL REFERENCES scheme (id),
                                      scheme_version    INT          NOT NULL,
                                      installment_no    INT          NOT NULL,
                                      percentage        NUMERIC(5,2) NOT NULL,
                                      release_condition VARCHAR(30)  NOT NULL,
                                      CONSTRAINT uq_disburse_rule UNIQUE (scheme_id, scheme_version, installment_no),
                                      CONSTRAINT ck_disburse_percentage CHECK (percentage > 0 AND percentage <= 100),
                                      CONSTRAINT ck_release_condition CHECK (release_condition IN
                                                                             ('ON_APPROVAL', 'ON_PROOF_VERIFIED', 'ON_UTILIZATION_CERT'))
);

CREATE TABLE regional_budget (
                                 id          BIGSERIAL PRIMARY KEY,
                                 scheme_id   BIGINT        NOT NULL REFERENCES scheme (id),
                                 district_id BIGINT        NOT NULL REFERENCES district (id),
                                 allocated   NUMERIC(14,2) NOT NULL DEFAULT 0,
                                 reserved    NUMERIC(14,2) NOT NULL DEFAULT 0,
                                 committed   NUMERIC(14,2) NOT NULL DEFAULT 0,
                                 disbursed   NUMERIC(14,2) NOT NULL DEFAULT 0,
                                 updated_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
                                 CONSTRAINT uq_budget_scheme_district UNIQUE (scheme_id, district_id),
                                 CONSTRAINT ck_budget_not_negative CHECK (
                                     allocated >= 0 AND reserved >= 0 AND committed >= 0 AND disbursed >= 0),
                                 CONSTRAINT ck_budget_not_overspent CHECK (reserved + committed + disbursed <= allocated)
);

-- ============================================
-- Migration: V3__create_beneficiary_table.sql
-- ============================================
CREATE TABLE beneficiary (
                             id                BIGSERIAL PRIMARY KEY,
                             full_name         VARCHAR(150)   NOT NULL,
                             date_of_birth     DATE           NOT NULL,
                             gender            VARCHAR(10)    NOT NULL,
                             phone             VARCHAR(15)    NOT NULL,
                             email             VARCHAR(150),
                             national_id_hash  VARCHAR(64)    NOT NULL,
                             national_id_last4 VARCHAR(4)     NOT NULL,
                             address_line      VARCHAR(255)   NOT NULL,
                             district_id       BIGINT         NOT NULL REFERENCES district (id),
                             category          VARCHAR(20)    NOT NULL,
                             annual_income     NUMERIC(14,2)  NOT NULL,
                             created_at        TIMESTAMPTZ    NOT NULL DEFAULT now(),
                             updated_at        TIMESTAMPTZ    NOT NULL DEFAULT now(),
                             CONSTRAINT uk_beneficiary_national_id UNIQUE (national_id_hash),
                             CONSTRAINT ck_beneficiary_gender CHECK (gender IN ('MALE', 'FEMALE', 'OTHER'))
);

CREATE INDEX idx_beneficiary_district ON beneficiary (district_id);

-- ============================================
-- Migration: V4__create_application_table.sql
-- ============================================
CREATE TABLE application (
                             id                 BIGSERIAL PRIMARY KEY,
                             application_number VARCHAR(30)   NOT NULL UNIQUE,
                             beneficiary_id     BIGINT        NOT NULL REFERENCES beneficiary (id),
                             scheme_id          BIGINT        NOT NULL REFERENCES scheme (id),
                             scheme_version     INT           NOT NULL,
                             district_id        BIGINT        NOT NULL REFERENCES district (id),
                             status             VARCHAR(30)   NOT NULL DEFAULT 'DRAFT',
                             amount_requested   NUMERIC(14,2) NOT NULL,
                             submitted_at       TIMESTAMPTZ,
                             created_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
                             updated_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
                             CONSTRAINT ck_application_amount CHECK (amount_requested > 0),
                             CONSTRAINT ck_application_status CHECK (status IN (
                                                                                'DRAFT', 'SUBMITTED', 'ELIGIBILITY_SCORED', 'FIELD_VERIFICATION',
                                                                                'DISTRICT_REVIEW', 'APPROVED', 'RETURNED_FOR_CORRECTION',
                                                                                'ON_HOLD', 'REJECTED'))
);

-- One active application per citizen per scheme (only REJECTED can be applied for again)
CREATE UNIQUE INDEX uq_one_active_application
    ON application (beneficiary_id, scheme_id)
    WHERE status <> 'REJECTED';

CREATE INDEX idx_application_district ON application (district_id);
CREATE INDEX idx_application_status ON application (status);

-- ============================================
-- Migration: V5__add_land_area_to_application.sql
-- ============================================
ALTER TABLE application ADD COLUMN land_area_acres NUMERIC(8,2);

ALTER TABLE application
    ADD CONSTRAINT ck_application_land CHECK (land_area_acres IS NULL OR land_area_acres >= 0);

-- ============================================
-- Migration: V6__create_eligibility_assessment_tables.sql
-- ============================================
CREATE TABLE eligibility_assessment (
                                        id              BIGSERIAL PRIMARY KEY,
                                        application_id  BIGINT       NOT NULL REFERENCES application (id),
                                        scheme_version  INT          NOT NULL,
                                        knockout_passed BOOLEAN      NOT NULL,
                                        total_score     NUMERIC(5,2) NOT NULL,
                                        routing         VARCHAR(20)  NOT NULL,
                                        assessed_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
                                        CONSTRAINT ck_assessment_routing CHECK (routing IN ('FAST_TRACK', 'FULL_FIELD_VISIT', 'AUTO_REJECTED')),
                                        CONSTRAINT ck_assessment_score CHECK (total_score >= 0 AND total_score <= 100)
);

CREATE INDEX idx_assessment_application ON eligibility_assessment (application_id);

CREATE TABLE criterion_result (
                                  id             BIGSERIAL PRIMARY KEY,
                                  assessment_id  BIGINT       NOT NULL REFERENCES eligibility_assessment (id),
                                  criterion_id   BIGINT       NOT NULL REFERENCES scheme_criterion (id),
                                  criterion_name VARCHAR(100) NOT NULL,
                                  criterion_type VARCHAR(10)  NOT NULL,
                                  passed         BOOLEAN,
                                  points_earned  NUMERIC(5,2),
                                  max_points     INT,
                                  detail         VARCHAR(255)
);

CREATE INDEX idx_criterion_result_assessment ON criterion_result (assessment_id);

-- ============================================
-- Migration: V7__create_verification_tables.sql
-- ============================================
CREATE TABLE verification_task (
                                   id             BIGSERIAL PRIMARY KEY,
                                   application_id BIGINT      NOT NULL REFERENCES application (id),
                                   district_id    BIGINT      NOT NULL REFERENCES district (id),
                                   officer_id     BIGINT,
                                   priority       VARCHAR(10) NOT NULL DEFAULT 'NORMAL',
                                   status         VARCHAR(10) NOT NULL DEFAULT 'PENDING',
                                   due_date       DATE        NOT NULL,
                                   created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
                                   completed_at   TIMESTAMPTZ,
                                   CONSTRAINT ck_task_priority CHECK (priority IN ('NORMAL', 'HIGH')),
                                   CONSTRAINT ck_task_status CHECK (status IN ('PENDING', 'COMPLETED', 'CANCELLED'))
);

CREATE UNIQUE INDEX uq_one_open_task_per_application
    ON verification_task (application_id) WHERE status = 'PENDING';

CREATE TABLE verification_report (
                                     id                  BIGSERIAL PRIMARY KEY,
                                     task_id             BIGINT        NOT NULL UNIQUE REFERENCES verification_task (id),
                                     application_id      BIGINT        NOT NULL REFERENCES application (id),
                                     officer_id          BIGINT,
                                     gps_latitude        NUMERIC(9,6)  NOT NULL,
                                     gps_longitude       NUMERIC(9,6)  NOT NULL,
                                     verified_land_acres NUMERIC(8,2),
                                     findings            VARCHAR(1000) NOT NULL,
                                     contradicts_claim   BOOLEAN       NOT NULL,
                                     submitted_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
                                     CONSTRAINT ck_report_lat CHECK (gps_latitude BETWEEN -90 AND 90),
                                     CONSTRAINT ck_report_lon CHECK (gps_longitude BETWEEN -180 AND 180)
);

CREATE TABLE approval_action (
                                 id             BIGSERIAL PRIMARY KEY,
                                 application_id BIGINT       NOT NULL REFERENCES application (id),
                                 officer_id     BIGINT,
                                 decision       VARCHAR(10)  NOT NULL,
                                 comment        VARCHAR(500) NOT NULL,
                                 decided_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
                                 CONSTRAINT ck_approval_decision CHECK (decision IN ('APPROVE', 'RETURN', 'REJECT'))
);

CREATE TABLE workflow_history (
                                  id             BIGSERIAL PRIMARY KEY,
                                  application_id BIGINT      NOT NULL REFERENCES application (id),
                                  from_status    VARCHAR(30),
                                  to_status      VARCHAR(30) NOT NULL,
                                  changed_by     BIGINT,
                                  comment        VARCHAR(500),
                                  changed_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_workflow_history_application ON workflow_history (application_id);

-- History is append-only: nobody can edit or delete it
CREATE FUNCTION block_history_changes() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'workflow_history is append-only';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_workflow_history_append_only
    BEFORE UPDATE OR DELETE ON workflow_history
    FOR EACH ROW EXECUTE FUNCTION block_history_changes();

-- ============================================
-- Migration: V8__add_finance_review_status.sql
-- ============================================
ALTER TABLE application DROP CONSTRAINT ck_application_status;

ALTER TABLE application ADD CONSTRAINT ck_application_status CHECK (status IN (
                                                                               'DRAFT', 'SUBMITTED', 'ELIGIBILITY_SCORED', 'FIELD_VERIFICATION',
                                                                               'DISTRICT_REVIEW', 'FINANCE_REVIEW', 'APPROVED', 'RETURNED_FOR_CORRECTION',
                                                                               'ON_HOLD', 'REJECTED'));


-- ============================================
-- Migration: V9__add_finance_stage_and_installments.sql
-- ============================================
-- 1. Which level made the decision: DISTRICT officer or FINANCE approver
ALTER TABLE approval_action
    ADD COLUMN stage VARCHAR(10) NOT NULL DEFAULT 'DISTRICT';

ALTER TABLE approval_action
    ADD CONSTRAINT ck_approval_stage CHECK (stage IN ('DISTRICT', 'FINANCE'));

-- 2. Payment plan: one row per installment, created when Finance approves
CREATE TABLE disbursement_installment (
                                          id                BIGSERIAL PRIMARY KEY,
                                          application_id    BIGINT        NOT NULL REFERENCES application (id),
                                          installment_no    INT           NOT NULL,
                                          percentage        NUMERIC(5,2)  NOT NULL,
                                          amount            NUMERIC(14,2) NOT NULL,
                                          release_condition VARCHAR(30)   NOT NULL,
                                          status            VARCHAR(20)   NOT NULL DEFAULT 'PLANNED',
                                          due_date          DATE,
                                          paid_at           TIMESTAMPTZ,
                                          payment_reference VARCHAR(60),
                                          created_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
                                          updated_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
                                          CONSTRAINT uq_installment_no UNIQUE (application_id, installment_no),
                                          CONSTRAINT ck_installment_amount CHECK (amount > 0),
                                          CONSTRAINT ck_installment_percentage CHECK (percentage > 0 AND percentage <= 100),
                                          CONSTRAINT ck_installment_condition CHECK (release_condition IN
                                                                                     ('ON_APPROVAL', 'ON_PROOF_VERIFIED', 'ON_UTILIZATION_CERT')),
                                          CONSTRAINT ck_installment_status CHECK (status IN
                                                                                  ('PLANNED', 'READY', 'PAID', 'SUSPENDED', 'CANCELLED'))
);

CREATE INDEX idx_installment_application ON disbursement_installment (application_id);
CREATE INDEX idx_installment_status ON disbursement_installment (status);

-- ============================================
-- Migration: V10__create_compliance_submission_table.sql
-- ============================================
CREATE TABLE compliance_submission (
                                       id             BIGSERIAL PRIMARY KEY,
                                       installment_id BIGINT        NOT NULL REFERENCES disbursement_installment (id),
                                       application_id BIGINT        NOT NULL REFERENCES application (id),
                                       description    VARCHAR(1000) NOT NULL,
                                       document_ref   VARCHAR(255)  NOT NULL,
                                       status         VARCHAR(20)   NOT NULL DEFAULT 'SUBMITTED',
                                       submitted_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
                                       reviewed_by    BIGINT,
                                       review_comment VARCHAR(500),
                                       reviewed_at    TIMESTAMPTZ,
                                       CONSTRAINT ck_submission_status CHECK (status IN ('SUBMITTED', 'VERIFIED', 'REJECTED'))
);

-- Only one proof can wait for review per installment at a time
CREATE UNIQUE INDEX uq_one_open_submission
    ON compliance_submission (installment_id) WHERE status = 'SUBMITTED';

CREATE INDEX idx_submission_application ON compliance_submission (application_id);

-- ============================================
-- Migration: V11__add_rule_description.sql
-- ============================================
-- A plain-English description of each rule, shown to officers and the admin
ALTER TABLE scheme_criterion ADD COLUMN description VARCHAR(300);

-- Existing rules (entered by SQL earlier) use their name as the description
UPDATE scheme_criterion SET description = name WHERE description IS NULL;

-- ============================================
-- Migration: V12__create_application_document_table.sql
-- ============================================
CREATE TABLE application_document (
                                      id             BIGSERIAL PRIMARY KEY,
                                      application_id BIGINT       NOT NULL REFERENCES application (id),
                                      doc_type       VARCHAR(40)  NOT NULL,
                                      original_name  VARCHAR(200) NOT NULL,
                                      content_type   VARCHAR(60)  NOT NULL,
                                      size_bytes     BIGINT       NOT NULL,
                                      sha256         CHAR(64)     NOT NULL,
                                      storage_key    VARCHAR(200) NOT NULL UNIQUE,
                                      uploaded_by    BIGINT,
                                      uploaded_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
                                      CONSTRAINT ck_doc_type CHECK (doc_type IN ('ID_PROOF', 'LAND_RECORD', 'BANK_PASSBOOK', 'INCOME_CERTIFICATE',
                                                                                 'CASTE_CERTIFICATE', 'PHOTO', 'PROOF_OF_WORK', 'UTILISATION_CERTIFICATE', 'OTHER')),
                                      CONSTRAINT ck_doc_size CHECK (size_bytes > 0 AND size_bytes <= 5242880),
                                      CONSTRAINT uq_doc_same_file UNIQUE (application_id, sha256)
);

CREATE INDEX idx_document_application ON application_document (application_id);


