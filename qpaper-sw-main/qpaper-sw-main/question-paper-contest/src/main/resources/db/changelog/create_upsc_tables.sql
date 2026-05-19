--liquibase formatted sql

-- =============================================
-- UPSC Question Paper Contest System
-- Liquibase Changelog
-- Database: PostgreSQL
-- Module: Core Application Tables
-- Created: 2026-02-15
-- Description:
--     Creates all core domain tables:
--         - exam_data
--         - subjects
--         - sub_subjects
--         - master_questions
--         - experts
--         - approvers
--         - question_expert_mapping
--         - question_approver_mapping
--         - expert_reviews
--         - admin_decisions
--         - contests
--         - contest_files
--         - final_submissions
--         - admin_to_exam
--         - resolutions
--     Includes:
--         - Primary Keys
--         - Foreign Keys
--         - Unique Constraints
--         - Business Indexes
-- =============================================

-- =============================================
-- CORE DOMAIN TABLES
-- UPSC Contest Management
-- =============================================


/* ============================================================
   1. EXAM_DATA
   ============================================================ */

--changeset upsc:1
CREATE TABLE IF NOT EXISTS exam_data (
    id BIGSERIAL PRIMARY KEY,
    exam_name VARCHAR(100) NOT NULL,
    exam_year VARCHAR(10) NOT NULL,
    exam_identifier VARCHAR(50) NOT NULL UNIQUE,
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
    rev_id INTEGER
);
--rollback DROP TABLE IF EXISTS exam_data CASCADE;

-- Needed for filtering exams
CREATE INDEX IF NOT EXISTS idx_exam_year_code
    ON exam_data (exam_year, exam_code);




/* ============================================================
   2. SUBJECTS
   ============================================================ */

--changeset upsc:2
CREATE TABLE IF NOT EXISTS subjects (
    id BIGSERIAL PRIMARY KEY,
    exam_data_id BIGINT NOT NULL,
    name VARCHAR(80) NOT NULL,
    subject_code VARCHAR(50) UNIQUE,
    total_no_of_questions INTEGER NOT NULL,
    min_experts_to_be_assigned INTEGER NOT NULL,
    maximum_experts_allowed INTEGER NOT NULL,
    created_by_user_stamp VARCHAR(100),
    updated_by_user_stamp VARCHAR(100),
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    CONSTRAINT fk_subject_exam
    FOREIGN KEY (exam_data_id)
    REFERENCES exam_data(id)
    ON DELETE CASCADE,
    CONSTRAINT uk_subject_exam_name
    UNIQUE (exam_data_id, name),
    CONSTRAINT uk_subject_exam_code
    UNIQUE (exam_data_id, subject_code)
);
--rollback DROP TABLE IF EXISTS subjects CASCADE;

-- FK index (mandatory for performance)
CREATE INDEX IF NOT EXISTS idx_subject_exam
    ON subjects (exam_data_id);



/* ============================================================
   3. SUB_SUBJECTS
   ============================================================ */

--changeset upsc:3
CREATE TABLE IF NOT EXISTS sub_subjects (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    subject_id BIGINT NOT NULL,
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    CONSTRAINT fk_sub_subject_subject
    FOREIGN KEY (subject_id)
    REFERENCES subjects(id)
    ON DELETE CASCADE,
    CONSTRAINT uk_sub_subject_name_subject
    UNIQUE (name, subject_id)
);
--rollback DROP TABLE IF EXISTS sub_subjects CASCADE;

CREATE INDEX IF NOT EXISTS idx_sub_subject_fk
    ON sub_subjects (subject_id);



/* ============================================================
   4. ADMIN_TO_EXAM
   ============================================================ */

--changeset upsc:4
CREATE TABLE IF NOT EXISTS admin_to_exam (
    id BIGSERIAL PRIMARY KEY,
    exam_id BIGINT NOT NULL,
    admin_uuid VARCHAR(36) NOT NULL,
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    CONSTRAINT fk_admin_exam
    FOREIGN KEY (exam_id)
    REFERENCES exam_data(id)
    ON DELETE CASCADE,
    CONSTRAINT uk_exam_admin UNIQUE (exam_id, admin_uuid)
);
--rollback DROP TABLE IF EXISTS admin_to_exam CASCADE;

CREATE INDEX IF NOT EXISTS idx_admin_exam
    ON admin_to_exam (exam_id);



/* ============================================================
   5. MASTER_QUESTIONS
   ============================================================ */

--changeset upsc:5
CREATE TABLE IF NOT EXISTS master_questions (
    id BIGSERIAL PRIMARY KEY,
    master_qn_code VARCHAR(200) UNIQUE,
    exam_name VARCHAR(50) NOT NULL,
    exam_year INTEGER NOT NULL,
    exam_identifier VARCHAR(255),
    set_a_no INTEGER,
    set_b_no INTEGER,
    set_c_no INTEGER,
    set_d_no INTEGER,
    key_answer VARCHAR(50),
    question_text TEXT,
    subject_id BIGINT,
    sub_subject INTEGER,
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
    CONSTRAINT fk_master_subject
    FOREIGN KEY (subject_id)
    REFERENCES subjects(id)
    ON DELETE SET NULL
);
--rollback DROP TABLE IF EXISTS master_questions CASCADE;

-- Core lookup indexes only
CREATE INDEX IF NOT EXISTS idx_master_exam_lookup
    ON master_questions (exam_name, exam_year);

CREATE INDEX IF NOT EXISTS idx_master_subject
    ON master_questions (subject_id);



/* ============================================================
   6. ADMIN_DECISIONS
   ============================================================ */

--changeset upsc:6
CREATE TABLE IF NOT EXISTS admin_decisions (
    id BIGSERIAL PRIMARY KEY,
    master_qn_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    final_answer VARCHAR(1),
    remarks TEXT,
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    CONSTRAINT fk_admin_decision_master
    FOREIGN KEY (master_qn_id)
    REFERENCES master_questions(id)
    ON DELETE CASCADE
);
--rollback DROP TABLE IF EXISTS admin_decisions CASCADE;

CREATE INDEX IF NOT EXISTS idx_admin_decision_master
    ON admin_decisions (master_qn_id);



/* ============================================================
   7. CONTESTS (10M+ Optimized)
   ============================================================ */

--changeset upsc:7
CREATE TABLE IF NOT EXISTS contests (
    id BIGSERIAL PRIMARY KEY,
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

    is_draft BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    submitted_at TIMESTAMP,
    resolved_at TIMESTAMP,

    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER
    );

--rollback DROP TABLE IF EXISTS contests CASCADE;

-- Core lookup
CREATE INDEX IF NOT EXISTS idx_contest_exam_identifier
    ON contests (exam_identifier);

CREATE INDEX IF NOT EXISTS idx_contest_subject
    ON contests (subject);

CREATE INDEX IF NOT EXISTS idx_contest_exam_subject
    ON contests (exam_name, exam_year, subject);

CREATE INDEX IF NOT EXISTS idx_contest_master_qn_code
    ON contests (master_qn_code);

CREATE INDEX IF NOT EXISTS idx_contest_candidate_email
    ON contests (candidate_email);

CREATE INDEX IF NOT EXISTS idx_contest_status
    ON contests (status);

-- For large table time filtering
CREATE INDEX IF NOT EXISTS idx_contest_created_at_brin
    ON contests USING BRIN (created_at);


/* ============================================================
   8. CONTEST_FILES
   ============================================================ */

--changeset upsc:8
CREATE TABLE IF NOT EXISTS contest_files (
    id BIGSERIAL PRIMARY KEY,
    contest_id BIGINT NOT NULL,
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
    CONSTRAINT fk_contest_files
    FOREIGN KEY (contest_id)
    REFERENCES contests(id)
    ON DELETE CASCADE
);
--rollback DROP TABLE IF EXISTS contest_files CASCADE;

CREATE INDEX IF NOT EXISTS idx_contest_files_fk
    ON contest_files (contest_id);



/* ============================================================
   9. FINAL_SUBMISSIONS
   ============================================================ */

--changeset upsc:9
CREATE TABLE IF NOT EXISTS final_submissions (
    id BIGSERIAL PRIMARY KEY,
    acknowledgement_no VARCHAR(100) NOT NULL UNIQUE,
    candidate_name VARCHAR(100) NOT NULL,
    candidate_email VARCHAR(100) NOT NULL,
    candidate_urn VARCHAR(50) NOT NULL,
    exam_name VARCHAR(50) NOT NULL,
    exam_identifier VARCHAR(50) NOT NULL DEFAULT '',
    exam_year INTEGER NOT NULL,
    subject VARCHAR(50) NOT NULL,
    set_code VARCHAR(1) NOT NULL,
    total_contests_submitted INTEGER NOT NULL,
    submitted_at TIMESTAMP,
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    CONSTRAINT uk_candidate_exam_subject
    UNIQUE (candidate_email, exam_identifier, exam_year, subject)
);
--rollback DROP TABLE IF EXISTS final_submissions CASCADE;

CREATE INDEX IF NOT EXISTS idx_submission_email_year
    ON final_submissions (candidate_email, exam_year);



/* ============================================================
   10. EXPERTS
   ============================================================ */

--changeset upsc:10
CREATE TABLE IF NOT EXISTS experts (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER
);
--rollback DROP TABLE IF EXISTS experts CASCADE;



/* ============================================================
   11. EXPERT_REVIEWS
   ============================================================ */

--changeset upsc:11
CREATE TABLE IF NOT EXISTS expert_reviews (
    id BIGSERIAL PRIMARY KEY,
    master_qn_code VARCHAR(50) NOT NULL,
    expert_identifier VARCHAR(255) NOT NULL,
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
    rev_id INTEGER
);
--rollback DROP TABLE IF EXISTS expert_reviews CASCADE;

CREATE INDEX IF NOT EXISTS idx_master_qn_code_review
    ON expert_reviews (master_qn_code);

CREATE INDEX IF NOT EXISTS idx_expert_identifier_review
    ON expert_reviews (expert_identifier);



/* ============================================================
   12. QUESTION_EXPERT_MAPPING
   ============================================================ */

--changeset upsc:12
CREATE TABLE IF NOT EXISTS question_expert_mapping (
    id BIGSERIAL PRIMARY KEY,
    master_qn_code VARCHAR(50) NOT NULL,
    expert_identifier VARCHAR(255) NOT NULL,
    expert_name VARCHAR(100),
    expert_email VARCHAR(100),
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER
);
--rollback DROP TABLE IF EXISTS question_expert_mapping CASCADE;

CREATE INDEX IF NOT EXISTS idx_qem_master
    ON question_expert_mapping (master_qn_code);

CREATE INDEX IF NOT EXISTS idx_qem_expert
    ON question_expert_mapping (expert_identifier);



/* ============================================================
   13. QUESTION_APPROVER_MAPPING
   ============================================================ */

--changeset upsc:13
CREATE TABLE IF NOT EXISTS question_approver_mapping (
    id BIGSERIAL PRIMARY KEY,
    master_qn_code VARCHAR(50) NOT NULL,
    approver_id VARCHAR(255) NOT NULL,  -- @Column(name="approver_id")
    approver_name VARCHAR(100),
    approver_email VARCHAR(100),
    assigned_date TIMESTAMP,
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER
);
--rollback DROP TABLE IF EXISTS question_approver_mapping CASCADE;

CREATE INDEX IF NOT EXISTS idx_qam_master
    ON question_approver_mapping (master_qn_code);

CREATE INDEX IF NOT EXISTS idx_qam_approver
    ON question_approver_mapping (approver_id);



/* ============================================================
   14. RESOLUTIONS
   ============================================================ */

--changeset upsc:14
CREATE TABLE IF NOT EXISTS resolutions (
    id BIGSERIAL PRIMARY KEY,
    master_qn_code VARCHAR(50) NOT NULL UNIQUE,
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
    resolved_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    CONSTRAINT fk_resolution_master
    FOREIGN KEY (master_qn_code)
    REFERENCES master_questions(master_qn_code)
    ON DELETE CASCADE
);
--rollback DROP TABLE IF EXISTS resolutions CASCADE;

CREATE INDEX IF NOT EXISTS idx_resolution_status
    ON resolutions (status);



/* ============================================================
   15. APPROVERS
   ============================================================ */

--changeset upsc:15
CREATE TABLE IF NOT EXISTS approvers (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    phone_number VARCHAR(255),
    designation VARCHAR(255),
    department VARCHAR(255),
    is_active BOOLEAN DEFAULT TRUE,
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER
);
--rollback DROP TABLE IF EXISTS approvers CASCADE;

CREATE INDEX IF NOT EXISTS idx_approver_active
    ON approvers (is_active);

