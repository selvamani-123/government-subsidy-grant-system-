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