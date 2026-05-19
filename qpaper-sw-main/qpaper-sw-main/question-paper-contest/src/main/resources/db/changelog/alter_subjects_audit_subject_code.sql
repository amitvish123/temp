--liquibase formatted sql

--changeset upsc:audit-3001a
ALTER TABLE subjects_audit ALTER COLUMN subject_code TYPE VARCHAR(50);
