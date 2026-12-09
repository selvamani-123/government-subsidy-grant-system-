-- V14: Add is_simulated flag to disbursement_installment to isolate mock treasury payments

ALTER TABLE disbursement_installment
    ADD COLUMN is_simulated BOOLEAN DEFAULT TRUE NOT NULL;

CREATE INDEX idx_installment_simulated ON disbursement_installment(is_simulated);
