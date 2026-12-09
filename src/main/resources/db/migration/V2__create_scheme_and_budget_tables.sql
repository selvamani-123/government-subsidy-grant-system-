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