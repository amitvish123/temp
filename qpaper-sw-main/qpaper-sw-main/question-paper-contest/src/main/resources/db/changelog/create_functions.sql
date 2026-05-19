-- =============================================
-- UPSC Question Paper Contest System
-- Liquibase Changelog
-- Database: PostgreSQL
-- Module: Audit Trigger Functions
-- Created: 2026-02-24
-- Description:
--     Creates audit trigger functions for all core domain tables:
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
--     Features:
--         - Captures UPDATE and DELETE
--         - Inserts full OLD row into corresponding audit table
--         - Explicit column mapping
--         - Compatible with enterprise audit schema
-- =============================================

--liquibase formatted sql
--changeset upsc:950 splitStatements:false runOnChange:true


/* ============================================================
   AUDIT FUNCTIONS (UPDATE + DELETE)
   ============================================================ */


/* 1️⃣ EXAM_DATA */
CREATE OR REPLACE FUNCTION fn_exam_data_audit()
RETURNS TRIGGER AS $$
BEGIN
INSERT INTO exam_data_audit (
    id,
    exam_name,
    exam_year,
    exam_identifier,
    exam_date,
    exam_contest_start_time,
    exam_contest_end_time,
    exam_code,
    created_by_user_stamp,
    updated_by_user_stamp,
    created_by,
    created_at,
    updated_by,
    updated_at,
    rev_id,
    action_type,
    changed_at
)
VALUES (
           OLD.id,
           OLD.exam_name,
           OLD.exam_year,
           OLD.exam_identifier,
           OLD.exam_date,
           OLD.exam_contest_start_time,
           OLD.exam_contest_end_time,
           OLD.exam_code,
           OLD.created_by_user_stamp,
           OLD.updated_by_user_stamp,
           OLD.created_by,
           OLD.created_at,
           OLD.updated_by,
           OLD.updated_at,
           OLD.rev_id,
           TG_OP,
           CURRENT_TIMESTAMP
       );

RETURN OLD;
END;
$$ LANGUAGE plpgsql;

/* 2️⃣ SUBJECTS */
CREATE OR REPLACE FUNCTION fn_subjects_audit()
RETURNS TRIGGER AS $$
BEGIN
INSERT INTO subjects_audit (
    id, exam_data_id, name, subject_code,
    total_no_of_questions,
    min_experts_to_be_assigned,
    maximum_experts_allowed,
    created_by_user_stamp,
    updated_by_user_stamp,
    created_by, created_at,
    updated_by, updated_at,
    rev_id, action_type, changed_at
)
VALUES (
           OLD.id, OLD.exam_data_id, OLD.name, OLD.subject_code,
           OLD.total_no_of_questions,
           OLD.min_experts_to_be_assigned,
           OLD.maximum_experts_allowed,
           OLD.created_by_user_stamp,
           OLD.updated_by_user_stamp,
           OLD.created_by, OLD.created_at,
           OLD.updated_by, OLD.updated_at,
           OLD.rev_id, TG_OP, CURRENT_TIMESTAMP
       );
RETURN OLD;
END;
$$ LANGUAGE plpgsql;


/* 3️⃣ SUB_SUBJECTS */
CREATE OR REPLACE FUNCTION fn_sub_subjects_audit()
RETURNS TRIGGER AS $$
BEGIN
INSERT INTO sub_subjects_audit (
    id, name, subject_id,
    created_by, created_at,
    updated_by, updated_at,
    rev_id, action_type, changed_at
)
VALUES (
           OLD.id, OLD.name, OLD.subject_id,
           OLD.created_by, OLD.created_at,
           OLD.updated_by, OLD.updated_at,
           OLD.rev_id, TG_OP, CURRENT_TIMESTAMP
       );
RETURN OLD;
END;
$$ LANGUAGE plpgsql;


/* 4️⃣ ADMIN_TO_EXAM */
CREATE OR REPLACE FUNCTION fn_admin_to_exam_audit()
RETURNS TRIGGER AS $$
BEGIN
INSERT INTO admin_to_exam_audit (
    id, exam_id, admin_uuid,
    created_by, created_at,
    updated_by, updated_at,
    rev_id, action_type, changed_at
)
VALUES (
           OLD.id, OLD.exam_id, OLD.admin_uuid,
           OLD.created_by, OLD.created_at,
           OLD.updated_by, OLD.updated_at,
           OLD.rev_id, TG_OP, CURRENT_TIMESTAMP
       );
RETURN OLD;
END;
$$ LANGUAGE plpgsql;


/* 5️⃣ MASTER_QUESTIONS */
CREATE OR REPLACE FUNCTION fn_master_questions_audit()
RETURNS TRIGGER AS $$
BEGIN
INSERT INTO master_questions_audit (
    id, master_qn_code, exam_name, exam_year,
    exam_identifier, set_a_no, set_b_no,
    set_c_no, set_d_no, key_answer,
    question_text, subject_id, sub_subject,
    english_qn_file_store_id, english_qn_file_name,
    hindi_qn_file_store_id, hindi_qn_file_name,
    is_finalized, recommended_option, recommended_decision,
    created_by_user_stamp,
    updated_by_user_stamp,
    created_by, created_at,
    updated_by, updated_at,
    rev_id, action_type, changed_at
)
VALUES (
           OLD.id, OLD.master_qn_code, OLD.exam_name, OLD.exam_year,
           OLD.exam_identifier, OLD.set_a_no, OLD.set_b_no,
           OLD.set_c_no, OLD.set_d_no, OLD.key_answer,
           OLD.question_text, OLD.subject_id, OLD.sub_subject,
           OLD.english_qn_file_store_id, OLD.english_qn_file_name,
           OLD.hindi_qn_file_store_id, OLD.hindi_qn_file_name,
           OLD.is_finalized, OLD.recommended_option, OLD.recommended_decision,
           OLD.created_by_user_stamp,
           OLD.updated_by_user_stamp,
           OLD.created_by, OLD.created_at,
           OLD.updated_by, OLD.updated_at,
           OLD.rev_id, TG_OP, CURRENT_TIMESTAMP
       );
RETURN OLD;
END;
$$ LANGUAGE plpgsql;


/* 6️⃣ ADMIN_DECISIONS */
CREATE OR REPLACE FUNCTION fn_admin_decisions_audit()
RETURNS TRIGGER AS $$
BEGIN
INSERT INTO admin_decisions_audit (
    id, master_qn_id, status,
    final_answer, remarks,
    created_by, created_at,
    updated_by, updated_at,
    rev_id, action_type, changed_at
)
VALUES (
           OLD.id, OLD.master_qn_id, OLD.status,
           OLD.final_answer, OLD.remarks,
           OLD.created_by, OLD.created_at,
           OLD.updated_by, OLD.updated_at,
           OLD.rev_id, TG_OP, CURRENT_TIMESTAMP
       );
RETURN OLD;
END;
$$ LANGUAGE plpgsql;


/* 7️⃣ CONTESTS */
CREATE OR REPLACE FUNCTION fn_contests_audit()
RETURNS TRIGGER AS $$
BEGIN
INSERT INTO contests_audit (
    id,
    master_qn_code,
    candidate_name,
    candidate_ph_num,
    candidate_urn,
    candidate_appln_num,
    candidate_roll_num,
    candidate_email,
    qn_num,
    set_code,
    key_answer,
    candidate_option,
    reason,
    exam_name,
    exam_year,
    exam_identifier,
    exam_date,
    subject,
    is_draft,
    status,
    submitted_at,
    resolved_at,
    created_by,
    created_at,
    updated_by,
    updated_at,
    rev_id,
    action_type,
    changed_at
)
VALUES (
           OLD.id,
           OLD.master_qn_code,
           OLD.candidate_name,
           OLD.candidate_ph_num,
           OLD.candidate_urn,
           OLD.candidate_appln_num,
           OLD.candidate_roll_num,
           OLD.candidate_email,
           OLD.qn_num,
           OLD.set_code,
           OLD.key_answer,
           OLD.candidate_option,
           OLD.reason,
           OLD.exam_name,
           OLD.exam_year,
           OLD.exam_identifier,
           OLD.exam_date,
           OLD.subject,
           OLD.is_draft,
           OLD.status,
           OLD.submitted_at,
           OLD.resolved_at,
           OLD.created_by,
           OLD.created_at,
           OLD.updated_by,
           OLD.updated_at,
           OLD.rev_id,
           TG_OP,
           CURRENT_TIMESTAMP
       );

RETURN OLD;
END;
$$ LANGUAGE plpgsql;


/* 8️⃣ CONTEST_FILES */
CREATE OR REPLACE FUNCTION fn_contest_files_audit()
RETURNS TRIGGER AS $$
BEGIN
INSERT INTO contest_files_audit (
    id,
    contest_id,
    file_name,
    file_store_id,
    file_size,
    file_type,
    source,
    author,
    page_num,
    uploaded_at,
    created_by,
    created_at,
    updated_by,
    updated_at,
    rev_id,
    action_type,
    changed_at
)
VALUES (
           OLD.id,
           OLD.contest_id,
           OLD.file_name,
           OLD.file_store_id,
           OLD.file_size,
           OLD.file_type,
           OLD.source,
           OLD.author,
           OLD.page_num,
           OLD.uploaded_at,
           OLD.created_by,
           OLD.created_at,
           OLD.updated_by,
           OLD.updated_at,
           OLD.rev_id,
           TG_OP,
           CURRENT_TIMESTAMP
       );

RETURN OLD;
END;
$$ LANGUAGE plpgsql;


/* 9️⃣ FINAL_SUBMISSIONS */
CREATE OR REPLACE FUNCTION fn_final_submissions_audit()
RETURNS TRIGGER AS $$
BEGIN
INSERT INTO final_submissions_audit (
    id, acknowledgement_no,
    candidate_email, exam_year,
    created_by, created_at,
    updated_by, updated_at,
    rev_id, action_type, changed_at
)
VALUES (
           OLD.id, OLD.acknowledgement_no,
           OLD.candidate_email, OLD.exam_year,
           OLD.created_by, OLD.created_at,
           OLD.updated_by, OLD.updated_at,
           OLD.rev_id, TG_OP, CURRENT_TIMESTAMP
       );
RETURN OLD;
END;
$$ LANGUAGE plpgsql;


/* 🔟 EXPERTS */
CREATE OR REPLACE FUNCTION fn_experts_audit()
RETURNS TRIGGER AS $$
BEGIN
INSERT INTO experts_audit (
    id,
    name,
    email,
    created_by,
    created_at,
    updated_by,
    updated_at,
    rev_id,
    action_type,
    changed_at
)
VALUES (
           OLD.id,
           OLD.name,
           OLD.email,
           OLD.created_by,
           OLD.created_at,
           OLD.updated_by,
           OLD.updated_at,
           OLD.rev_id,
           TG_OP,
           CURRENT_TIMESTAMP
       );

RETURN OLD;
END;
$$ LANGUAGE plpgsql;


/* 1️⃣1️⃣ EXPERT_REVIEWS */
CREATE OR REPLACE FUNCTION fn_expert_reviews_audit()
RETURNS TRIGGER AS $$
BEGIN
INSERT INTO expert_reviews_audit (
    id,
    master_qn_code,
    expert_identifier,
    expert_name,
    expert_email,
    review_text,
    recommended_option,
    recommended_decision,
    declaration,
    file_name,
    file_store_id,
    created_by,
    created_at,
    updated_by,
    updated_at,
    rev_id,
    action_type,
    changed_at
)
VALUES (
           OLD.id,
           OLD.master_qn_code,
           OLD.expert_identifier,
           OLD.expert_name,
           OLD.expert_email,
           OLD.review_text,
           OLD.recommended_option,
           OLD.recommended_decision,
           OLD.declaration,
           OLD.file_name,
           OLD.file_store_id,
           OLD.created_by,
           OLD.created_at,
           OLD.updated_by,
           OLD.updated_at,
           OLD.rev_id,
           TG_OP,
           CURRENT_TIMESTAMP
       );

RETURN OLD;
END;
$$ LANGUAGE plpgsql;


/* 1️⃣2️⃣ QUESTION_EXPERT_MAPPING */
CREATE OR REPLACE FUNCTION fn_question_expert_mapping_audit()
RETURNS TRIGGER AS $$
BEGIN
INSERT INTO question_expert_mapping_audit (
    id, master_qn_code,
    expert_identifier,
    created_by, created_at,
    updated_by, updated_at,
    rev_id, action_type, changed_at
)
VALUES (
           OLD.id, OLD.master_qn_code,
           OLD.expert_identifier,
           OLD.created_by, OLD.created_at,
           OLD.updated_by, OLD.updated_at,
           OLD.rev_id, TG_OP, CURRENT_TIMESTAMP
       );
RETURN OLD;
END;
$$ LANGUAGE plpgsql;


/* 1️⃣3️⃣ QUESTION_APPROVER_MAPPING */
CREATE OR REPLACE FUNCTION fn_question_approver_mapping_audit()
RETURNS TRIGGER AS $$
BEGIN
INSERT INTO question_approver_mapping_audit (
    id, master_qn_code,
    approver_id,
    created_by, created_at,
    updated_by, updated_at,
    rev_id, action_type, changed_at
)
VALUES (
           OLD.id, OLD.master_qn_code,
           OLD.approver_id,
           OLD.created_by, OLD.created_at,
           OLD.updated_by, OLD.updated_at,
           OLD.rev_id, TG_OP, CURRENT_TIMESTAMP
       );
RETURN OLD;
END;
$$ LANGUAGE plpgsql;


/* 1️⃣4️⃣ RESOLUTIONS */
CREATE OR REPLACE FUNCTION fn_resolutions_audit()
RETURNS TRIGGER AS $$
BEGIN
INSERT INTO resolutions_audit (
    id,
    master_qn_code,
    status,
    approver_identifier,
    remarks,
    review_text,
    recommended_option,
    recommended_decision,
    declaration,
    approver_name,
    approver_email,
    approver_option,
    file_name,
    file_store_id,
    total_contests_resolved,
    total_reviews_resolved,
    resolved_at,
    created_by,
    created_at,
    updated_by,
    updated_at,
    rev_id,
    action_type,
    changed_at
)
VALUES (
           OLD.id,
           OLD.master_qn_code,
           OLD.status,
           OLD.approver_identifier,
           OLD.remarks,
           OLD.review_text,
           OLD.recommended_option,
           OLD.recommended_decision,
           OLD.declaration,
           OLD.approver_name,
           OLD.approver_email,
           OLD.approver_option,
           OLD.file_name,
           OLD.file_store_id,
           OLD.total_contests_resolved,
           OLD.total_reviews_resolved,
           OLD.resolved_at,
           OLD.created_by,
           OLD.created_at,
           OLD.updated_by,
           OLD.updated_at,
           OLD.rev_id,
           TG_OP,
           CURRENT_TIMESTAMP
       );

RETURN OLD;
END;
$$ LANGUAGE plpgsql;


/* 1️⃣5️⃣ APPROVERS */
CREATE OR REPLACE FUNCTION fn_approvers_audit()
RETURNS TRIGGER AS $$
BEGIN
INSERT INTO approvers_audit (
    id, name, email,
    created_by, created_at,
    updated_by, updated_at,
    rev_id, action_type, changed_at
)
VALUES (
           OLD.id, OLD.name, OLD.email,
           OLD.created_by, OLD.created_at,
           OLD.updated_by, OLD.updated_at,
           OLD.rev_id, TG_OP, CURRENT_TIMESTAMP
       );
RETURN OLD;
END;
$$ LANGUAGE plpgsql;