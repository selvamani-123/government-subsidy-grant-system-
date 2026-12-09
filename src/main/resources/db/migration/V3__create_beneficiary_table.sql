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