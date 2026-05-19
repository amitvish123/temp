-- =============================================
-- UPSC Question Paper Contest System
-- Liquibase Changelog
-- Database: PostgreSQL
-- Module: Audit Tables
-- Created: 2026-02-24
-- Description:
--     Creates audit tables for all core domain tables:
--         - exam_data_audit
--         - subjects_audit
--         - sub_subjects_audit
--         - master_questions_audit
--         - experts_audit
--         - approvers_audit
--         - question_expert_mapping_audit
--         - question_approver_mapping_audit
--         - expert_reviews_audit
--         - admin_decisions_audit
--         - contests_audit
--         - contest_files_audit
--         - final_submissions_audit
--         - admin_to_exam_audit
--         - resolutions_audit
--     Includes:
--         - Full mirror of main table columns
--         - Metadata fields (created_by, created_at, updated_by, updated_at, rev_id)
--         - action_type (INSERT/UPDATE/DELETE)
--         - changed_at (audit timestamp)
--     Notes:
--         - No Primary Keys
--         - No Foreign Keys
--         - No Unique Constraints
--         - Designed for trigger-based auditing
-- =============================================

--liquibase formatted sql

/* ============================================================
   1. EXAM_DATA_AUDIT
   ============================================================ */
--changeset upsc:audit-3000
CREATE TABLE IF NOT EXISTS exam_data_audit (
                                               id BIGINT,
                                               exam_name VARCHAR(100),
    exam_year VARCHAR(10),
    exam_identifier VARCHAR(50),
    exam_date DATE,

    exam_contest_start_time TIMESTAMP,
    exam_contest_end_time TIMESTAMP,

    exam_code VARCHAR(20),
    created_by_user_stamp VARCHAR(100),
    updated_by_user_stamp VARCHAR(100),
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,

    action_type VARCHAR(10) NOT NULL CHECK (action_type IN ('UPDATE','DELETE')),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );
--rollback DROP TABLE IF EXISTS exam_data_audit;

CREATE INDEX IF NOT EXISTS idx_exam_data_audit_id_rev
    ON exam_data_audit (id, rev_id);

CREATE INDEX IF NOT EXISTS brin_exam_data_audit_changed_at
    ON exam_data_audit USING BRIN (changed_at)
    WITH (pages_per_range = 128);



/* ============================================================
   2. SUBJECTS_AUDIT
   ============================================================ */
--changeset upsc:audit-3001
CREATE TABLE IF NOT EXISTS subjects_audit (
                                              id BIGINT,
                                              exam_data_id BIGINT,
                                              name VARCHAR(80),
    subject_code VARCHAR(20),
    total_no_of_questions INTEGER,
    min_experts_to_be_assigned INTEGER,
    maximum_experts_allowed INTEGER,
    created_by_user_stamp VARCHAR(100),
    updated_by_user_stamp VARCHAR(100),
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    action_type VARCHAR(10) NOT NULL CHECK (action_type IN ('UPDATE','DELETE')),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE INDEX IF NOT EXISTS idx_subjects_audit_id_rev
    ON subjects_audit (id, rev_id);

CREATE INDEX IF NOT EXISTS brin_subjects_audit_changed_at
    ON subjects_audit USING BRIN (changed_at)
    WITH (pages_per_range = 128);



/* ============================================================
   3. SUB_SUBJECTS_AUDIT
   ============================================================ */
--changeset upsc:audit-3002
CREATE TABLE IF NOT EXISTS sub_subjects_audit (
                                                  id BIGINT,
                                                  name VARCHAR(100),
    subject_id BIGINT,
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    action_type VARCHAR(10) NOT NULL CHECK (action_type IN ('UPDATE','DELETE')),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE INDEX IF NOT EXISTS idx_sub_subjects_audit_id_rev
    ON sub_subjects_audit (id, rev_id);

CREATE INDEX IF NOT EXISTS brin_sub_subjects_audit_changed_at
    ON sub_subjects_audit USING BRIN (changed_at)
    WITH (pages_per_range = 128);



/* ============================================================
   4. ADMIN_TO_EXAM_AUDIT
   ============================================================ */
--changeset upsc:audit-3003
CREATE TABLE IF NOT EXISTS admin_to_exam_audit (
                                                   id BIGINT,
                                                   exam_id BIGINT,
                                                   admin_uuid VARCHAR(36),
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    action_type VARCHAR(10) NOT NULL CHECK (action_type IN ('UPDATE','DELETE')),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE INDEX IF NOT EXISTS idx_admin_to_exam_audit_id_rev
    ON admin_to_exam_audit (id, rev_id);

CREATE INDEX IF NOT EXISTS brin_admin_to_exam_audit_changed_at
    ON admin_to_exam_audit USING BRIN (changed_at)
    WITH (pages_per_range = 128);



/* ============================================================
   5. MASTER_QUESTIONS_AUDIT
   ============================================================ */
--changeset upsc:audit-3004
CREATE TABLE IF NOT EXISTS master_questions_audit (
                                                      id BIGINT,
                                                      master_qn_code VARCHAR(200),
    exam_name VARCHAR(50),
    exam_year INTEGER,
    exam_identifier VARCHAR(255),
    set_a_no INTEGER,
    set_b_no INTEGER,
    set_c_no INTEGER,
    set_d_no INTEGER,
    key_answer VARCHAR(50),
    question_text TEXT,
    subject_id BIGINT,
    sub_subject BIGINT,
    english_qn_file_store_id VARCHAR(100),
    english_qn_file_name VARCHAR(100),
    hindi_qn_file_store_id VARCHAR(100),
    hindi_qn_file_name VARCHAR(100),
    is_finalized BOOLEAN,
    recommended_option VARCHAR(10),
    recommended_decision VARCHAR(50),
    created_by_user_stamp VARCHAR(100),
    updated_by_user_stamp VARCHAR(100),
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    action_type VARCHAR(10) NOT NULL CHECK (action_type IN ('UPDATE','DELETE')),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE INDEX IF NOT EXISTS idx_master_questions_audit_id_rev
    ON master_questions_audit (id, rev_id);

CREATE INDEX IF NOT EXISTS brin_master_questions_audit_changed_at
    ON master_questions_audit USING BRIN (changed_at)
    WITH (pages_per_range = 128);


/* ============================================================
   6. ADMIN_DECISIONS_AUDIT
   ============================================================ */
--changeset upsc:audit-3005
CREATE TABLE IF NOT EXISTS admin_decisions_audit (
                                                     id BIGINT,
                                                     master_qn_id BIGINT,
                                                     status VARCHAR(20),
    final_answer VARCHAR(1),
    remarks TEXT,
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    action_type VARCHAR(10) NOT NULL CHECK (action_type IN ('UPDATE','DELETE')),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE INDEX IF NOT EXISTS idx_admin_decisions_audit_id_rev
    ON admin_decisions_audit (id, rev_id);

CREATE INDEX IF NOT EXISTS brin_admin_decisions_audit_changed_at
    ON admin_decisions_audit USING BRIN (changed_at)
    WITH (pages_per_range = 128);



/* ============================================================
   7. CONTESTS_AUDIT (High Volume)
   ============================================================ */
--changeset upsc:3006
--changeset upsc:audit-3006-fixed

CREATE TABLE IF NOT EXISTS contests_audit (

                                              id BIGINT,

                                              master_qn_code VARCHAR(50),

    candidate_name VARCHAR(50),
    candidate_ph_num VARCHAR(50),
    candidate_urn VARCHAR(50),
    candidate_appln_num VARCHAR(50),
    candidate_roll_num VARCHAR(50),
    candidate_email VARCHAR(100),

    qn_num INTEGER,
    set_code VARCHAR(1),
    key_answer VARCHAR(50),
    candidate_option VARCHAR(1),

    reason TEXT,

    exam_name TEXT,
    exam_year INTEGER,
    exam_identifier VARCHAR(255),
    exam_date TIMESTAMP,

    subject VARCHAR(50),

    is_draft BOOLEAN,
    status VARCHAR(20),

    submitted_at TIMESTAMP,
    resolved_at TIMESTAMP,

    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,

    action_type VARCHAR(10) NOT NULL CHECK (action_type IN ('UPDATE','DELETE')),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

--rollback DROP TABLE IF EXISTS contests_audit;

CREATE INDEX IF NOT EXISTS idx_contests_audit_id_rev
    ON contests_audit (id, rev_id);

CREATE INDEX IF NOT EXISTS idx_contests_audit_changed_at
    ON contests_audit (changed_at);

CREATE INDEX IF NOT EXISTS idx_contests_audit_exam_identifier
    ON contests_audit (exam_identifier);

/* ============================================================
   8. CONTEST_FILES_AUDIT
   ============================================================ */
--changeset upsc:audit-3007
CREATE TABLE IF NOT EXISTS contest_files_audit (
    id BIGINT,
    contest_id BIGINT,
    file_name TEXT,
    file_store_id TEXT,
    file_size BIGINT,
    file_type VARCHAR(100),
    source VARCHAR(100),
    author VARCHAR(100),
    page_num INTEGER,
    uploaded_at TIMESTAMP,
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    action_type VARCHAR(10) NOT NULL CHECK (action_type IN ('UPDATE','DELETE')),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE INDEX IF NOT EXISTS idx_contest_files_audit_id_rev
    ON contest_files_audit (id, rev_id);

CREATE INDEX IF NOT EXISTS brin_contest_files_audit_changed_at
    ON contest_files_audit USING BRIN (changed_at)
    WITH (pages_per_range = 128);



/* ============================================================
   9. FINAL_SUBMISSIONS_AUDIT
   ============================================================ */
--changeset upsc:audit-3008
CREATE TABLE IF NOT EXISTS final_submissions_audit (
                                                       id BIGINT,
                                                       acknowledgement_no VARCHAR(100),
    candidate_email VARCHAR(100),
    exam_year INTEGER,
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    action_type VARCHAR(10) NOT NULL CHECK (action_type IN ('UPDATE','DELETE')),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE INDEX IF NOT EXISTS idx_final_submissions_audit_id_rev
    ON final_submissions_audit (id, rev_id);

CREATE INDEX IF NOT EXISTS brin_final_submissions_audit_changed_at
    ON final_submissions_audit USING BRIN (changed_at)
    WITH (pages_per_range = 128);



/* ============================================================
   10. EXPERTS_AUDIT
   ============================================================ */
--changeset upsc:audit-3009
CREATE TABLE IF NOT EXISTS experts_audit (
                                             id BIGINT,
                                             name VARCHAR(50),
    email VARCHAR(100),
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    action_type VARCHAR(10) NOT NULL CHECK (action_type IN ('UPDATE','DELETE')),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );
--rollback DROP TABLE IF EXISTS experts_audit;



/* ============================================================
   11. EXPERT_REVIEWS_AUDIT
   ============================================================ */
--changeset upsc:audit-3010
CREATE TABLE IF NOT EXISTS expert_reviews_audit (
                                                    id BIGINT,
                                                    master_qn_code VARCHAR(50),
    expert_identifier VARCHAR(255),
    expert_name VARCHAR(255),
    expert_email VARCHAR(255),

    review_text TEXT,
    recommended_option VARCHAR(50),
    recommended_decision VARCHAR(255),
    declaration BOOLEAN,

    file_name TEXT,
    file_store_id TEXT,

    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    action_type VARCHAR(10) NOT NULL CHECK (action_type IN ('UPDATE','DELETE')),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE INDEX IF NOT EXISTS idx_experts_audit_id_rev
    ON experts_audit (id, rev_id);

CREATE INDEX IF NOT EXISTS brin_experts_audit_changed_at
    ON experts_audit USING BRIN (changed_at)
    WITH (pages_per_range = 128);



/* ============================================================
   12. QUESTION_EXPERT_MAPPING_AUDIT
   ============================================================ */
--changeset upsc:audit-3011
CREATE TABLE IF NOT EXISTS question_expert_mapping_audit (
                                                             id BIGINT,
                                                             master_qn_code VARCHAR(50),
    expert_identifier VARCHAR(255),
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    action_type VARCHAR(10) NOT NULL CHECK (action_type IN ('UPDATE','DELETE')),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE INDEX IF NOT EXISTS idx_question_expert_mapping_audit_id_rev
    ON question_expert_mapping_audit (id, rev_id);

CREATE INDEX IF NOT EXISTS brin_question_expert_mapping_audit_changed_at
    ON question_expert_mapping_audit USING BRIN (changed_at)
    WITH (pages_per_range = 128);



/* ============================================================
   13. QUESTION_APPROVER_MAPPING_AUDIT
   ============================================================ */
--changeset upsc:audit-3012
CREATE TABLE IF NOT EXISTS question_approver_mapping_audit (
                                                               id BIGINT,
                                                               master_qn_code VARCHAR(50),
    approver_id VARCHAR(255),
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    action_type VARCHAR(10) NOT NULL CHECK (action_type IN ('UPDATE','DELETE')),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE INDEX IF NOT EXISTS idx_question_approver_mapping_audit_id_rev
    ON question_approver_mapping_audit (id, rev_id);

CREATE INDEX IF NOT EXISTS brin_question_approver_mapping_audit_changed_at
    ON question_approver_mapping_audit USING BRIN (changed_at)
    WITH (pages_per_range = 128);



/* ============================================================
   14. RESOLUTIONS_AUDIT
   ============================================================ */
--changeset upsc:audit-3013
CREATE TABLE IF NOT EXISTS resolutions_audit (
    id BIGINT,
    master_qn_code VARCHAR(50),
    status VARCHAR(20),
    approver_identifier VARCHAR(255),
    remarks TEXT,
    review_text TEXT,
    recommended_option VARCHAR(50),
    recommended_decision VARCHAR(255),
    declaration BOOLEAN,
    approver_name VARCHAR(255),
    approver_email VARCHAR(255),
    approver_option VARCHAR(50),
    file_name TEXT,
    file_store_id TEXT,
    total_contests_resolved INTEGER,
    total_reviews_resolved INTEGER,
    resolved_at TIMESTAMP,
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    action_type VARCHAR(10) NOT NULL CHECK (action_type IN ('UPDATE','DELETE')),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );
--rollback DROP TABLE IF EXISTS resolutions_audit;
CREATE INDEX IF NOT EXISTS idx_resolutions_audit_id_rev
    ON resolutions_audit (id, rev_id);

CREATE INDEX IF NOT EXISTS brin_resolutions_audit_changed_at
    ON resolutions_audit USING BRIN (changed_at)
    WITH (pages_per_range = 128);



/* ============================================================
   15. APPROVERS_AUDIT
   ============================================================ */
--changeset upsc:audit-3014
CREATE TABLE IF NOT EXISTS approvers_audit (
                                               id BIGINT,
                                               name VARCHAR(255),
    email VARCHAR(255),
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    action_type VARCHAR(10) NOT NULL CHECK (action_type IN ('UPDATE','DELETE')),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE INDEX IF NOT EXISTS idx_approvers_audit_id_rev
    ON approvers_audit (id, rev_id);

CREATE INDEX IF NOT EXISTS brin_approvers_audit_changed_at
    ON approvers_audit USING BRIN (changed_at)
    WITH (pages_per_range = 128);