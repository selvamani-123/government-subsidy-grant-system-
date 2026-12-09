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