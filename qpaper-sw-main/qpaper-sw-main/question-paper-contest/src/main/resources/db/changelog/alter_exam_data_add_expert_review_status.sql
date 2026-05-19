--liquibase formatted sql

--changeset upsc:exam-data-add-expert-review-status-001
ALTER TABLE exam_data ADD COLUMN IF NOT EXISTS expert_review_status VARCHAR(20);
--rollback ALTER TABLE exam_data DROP COLUMN IF EXISTS expert_review_status;

--changeset upsc:exam-data-audit-add-expert-review-status-001
ALTER TABLE exam_data_audit ADD COLUMN IF NOT EXISTS expert_review_status VARCHAR(20);
--rollback ALTER TABLE exam_data_audit DROP COLUMN IF EXISTS expert_review_status;

--changeset upsc:exam-data-default-expert-review-status-001
UPDATE exam_data SET expert_review_status = 'PENDING' WHERE expert_review_status IS NULL;
--rollback UPDATE exam_data SET expert_review_status = NULL WHERE expert_review_status = 'PENDING';
