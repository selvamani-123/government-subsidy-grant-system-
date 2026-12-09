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