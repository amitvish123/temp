--liquibase formatted sql

--changeset upsc:contests-widen-001
ALTER TABLE contests ALTER COLUMN subject TYPE VARCHAR(255);
ALTER TABLE contests ALTER COLUMN master_qn_code TYPE VARCHAR(255);

--changeset upsc:contests-audit-widen-001
ALTER TABLE contests_audit ALTER COLUMN subject TYPE VARCHAR(255);
ALTER TABLE contests_audit ALTER COLUMN master_qn_code TYPE VARCHAR(255);

--changeset upsc:question-expert-mapping-widen-001
ALTER TABLE question_expert_mapping ALTER COLUMN master_qn_code TYPE VARCHAR(255);

--changeset upsc:question-expert-mapping-audit-widen-001
ALTER TABLE question_expert_mapping_audit ALTER COLUMN master_qn_code TYPE VARCHAR(255);

--changeset upsc:question-approver-mapping-widen-001
ALTER TABLE question_approver_mapping ALTER COLUMN master_qn_code TYPE VARCHAR(255);

--changeset upsc:question-approver-mapping-audit-widen-001
ALTER TABLE question_approver_mapping_audit ALTER COLUMN master_qn_code TYPE VARCHAR(255);

--changeset upsc:expert-reviews-widen-001
ALTER TABLE expert_reviews ALTER COLUMN master_qn_code TYPE VARCHAR(255);

--changeset upsc:expert-reviews-audit-widen-001
ALTER TABLE expert_reviews_audit ALTER COLUMN master_qn_code TYPE VARCHAR(255);

--changeset upsc:resolutions-widen-001
ALTER TABLE resolutions ALTER COLUMN master_qn_code TYPE VARCHAR(255);

--changeset upsc:resolutions-audit-widen-001
ALTER TABLE resolutions_audit ALTER COLUMN master_qn_code TYPE VARCHAR(255);

--changeset upsc:contests-widen-candidate-name-001
ALTER TABLE contests ALTER COLUMN candidate_name TYPE VARCHAR(100);

--changeset upsc:contests-audit-widen-candidate-name-001
ALTER TABLE contests_audit ALTER COLUMN candidate_name TYPE VARCHAR(100);
