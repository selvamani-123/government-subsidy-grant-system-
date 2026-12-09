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