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