ALTER TABLE application DROP CONSTRAINT ck_application_status;

ALTER TABLE application ADD CONSTRAINT ck_application_status CHECK (status IN (
                                                                               'DRAFT', 'SUBMITTED', 'ELIGIBILITY_SCORED', 'FIELD_VERIFICATION',
                                                                               'DISTRICT_REVIEW', 'FINANCE_REVIEW', 'APPROVED', 'RETURNED_FOR_CORRECTION',
                                                                               'ON_HOLD', 'REJECTED'));
