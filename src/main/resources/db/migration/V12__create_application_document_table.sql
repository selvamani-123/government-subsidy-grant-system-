CREATE TABLE application_document (
                                      id             BIGSERIAL PRIMARY KEY,
                                      application_id BIGINT       NOT NULL REFERENCES application (id),
                                      doc_type       VARCHAR(40)  NOT NULL,
                                      original_name  VARCHAR(200) NOT NULL,
                                      content_type   VARCHAR(60)  NOT NULL,
                                      size_bytes     BIGINT       NOT NULL,
                                      sha256         CHAR(64)     NOT NULL,
                                      storage_key    VARCHAR(200) NOT NULL UNIQUE,
                                      uploaded_by    BIGINT,
                                      uploaded_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
                                      CONSTRAINT ck_doc_type CHECK (doc_type IN ('ID_PROOF', 'LAND_RECORD', 'BANK_PASSBOOK', 'INCOME_CERTIFICATE',
                                                                                 'CASTE_CERTIFICATE', 'PHOTO', 'PROOF_OF_WORK', 'UTILISATION_CERTIFICATE', 'OTHER')),
                                      CONSTRAINT ck_doc_size CHECK (size_bytes > 0 AND size_bytes <= 5242880),
                                      CONSTRAINT uq_doc_same_file UNIQUE (application_id, sha256)
);

CREATE INDEX idx_document_application ON application_document (application_id);