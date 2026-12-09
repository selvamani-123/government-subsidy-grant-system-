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