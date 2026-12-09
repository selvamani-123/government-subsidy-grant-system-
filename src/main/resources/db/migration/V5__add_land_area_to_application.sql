ALTER TABLE application ADD COLUMN land_area_acres NUMERIC(8,2);

ALTER TABLE application
    ADD CONSTRAINT ck_application_land CHECK (land_area_acres IS NULL OR land_area_acres >= 0);