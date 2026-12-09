-- V13: Link beneficiary to app_user for account-level data isolation and add performance indexes

ALTER TABLE beneficiary
    ADD COLUMN user_id BIGINT REFERENCES app_user(id);

CREATE UNIQUE INDEX uq_beneficiary_user_id ON beneficiary(user_id) WHERE user_id IS NOT NULL;
CREATE INDEX idx_beneficiary_user_id ON beneficiary(user_id);

CREATE INDEX idx_application_beneficiary_id ON application(beneficiary_id);
CREATE INDEX idx_disbursement_payment_ref ON disbursement_installment(payment_reference);
CREATE INDEX idx_workflow_history_app_id ON workflow_history(application_id);
