-- =============================================
-- UPSC Question Paper Contest System
-- Liquibase Changelog
-- Database: PostgreSQL
-- Module: Audit Triggers
-- Created: 2026-02-24
-- Description:
--     Creates audit triggers for all core domain tables:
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
--         - AFTER UPDATE OR DELETE
--         - Calls corresponding audit functions
--         - Safe re-run using IF NOT EXISTS logic
-- =============================================

--liquibase formatted sql
--changeset upsc:901 runOnChange:true splitStatements:false


/* ============================================================
   AUDIT TRIGGERS (CREATE IF NOT EXISTS STYLE)
   ============================================================ */


/* 1️⃣ EXAM_DATA */
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_trigger
        WHERE tgname = 'trg_exam_data_audit'
        AND tgrelid = 'exam_data'::regclass
    ) THEN
CREATE TRIGGER trg_exam_data_audit
    AFTER UPDATE OR DELETE ON exam_data
        FOR EACH ROW
        EXECUTE FUNCTION fn_exam_data_audit();
END IF;
END$$;


/* 2️⃣ SUBJECTS */
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_trigger
        WHERE tgname = 'trg_subjects_audit'
        AND tgrelid = 'subjects'::regclass
    ) THEN
CREATE TRIGGER trg_subjects_audit
    AFTER UPDATE OR DELETE ON subjects
        FOR EACH ROW
        EXECUTE FUNCTION fn_subjects_audit();
END IF;
END$$;


/* 3️⃣ SUB_SUBJECTS */
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_trigger
        WHERE tgname = 'trg_sub_subjects_audit'
        AND tgrelid = 'sub_subjects'::regclass
    ) THEN
CREATE TRIGGER trg_sub_subjects_audit
    AFTER UPDATE OR DELETE ON sub_subjects
        FOR EACH ROW
        EXECUTE FUNCTION fn_sub_subjects_audit();
END IF;
END$$;


/* 4️⃣ MASTER_QUESTIONS */
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_trigger
        WHERE tgname = 'trg_master_questions_audit'
        AND tgrelid = 'master_questions'::regclass
    ) THEN
CREATE TRIGGER trg_master_questions_audit
    AFTER UPDATE OR DELETE ON master_questions
        FOR EACH ROW
        EXECUTE FUNCTION fn_master_questions_audit();
END IF;
END$$;


/* 5️⃣ EXPERTS */
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_trigger
        WHERE tgname = 'trg_experts_audit'
        AND tgrelid = 'experts'::regclass
    ) THEN
CREATE TRIGGER trg_experts_audit
    AFTER UPDATE OR DELETE ON experts
        FOR EACH ROW
        EXECUTE FUNCTION fn_experts_audit();
END IF;
END$$;


/* 6️⃣ APPROVERS */
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_trigger
        WHERE tgname = 'trg_approvers_audit'
        AND tgrelid = 'approvers'::regclass
    ) THEN
CREATE TRIGGER trg_approvers_audit
    AFTER UPDATE OR DELETE ON approvers
        FOR EACH ROW
        EXECUTE FUNCTION fn_approvers_audit();
END IF;
END$$;


/* 7️⃣ QUESTION_EXPERT_MAPPING */
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_trigger
        WHERE tgname = 'trg_question_expert_mapping_audit'
        AND tgrelid = 'question_expert_mapping'::regclass
    ) THEN
CREATE TRIGGER trg_question_expert_mapping_audit
    AFTER UPDATE OR DELETE ON question_expert_mapping
        FOR EACH ROW
        EXECUTE FUNCTION fn_question_expert_mapping_audit();
END IF;
END$$;


/* 8️⃣ QUESTION_APPROVER_MAPPING */
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_trigger
        WHERE tgname = 'trg_question_approver_mapping_audit'
        AND tgrelid = 'question_approver_mapping'::regclass
    ) THEN
CREATE TRIGGER trg_question_approver_mapping_audit
    AFTER UPDATE OR DELETE ON question_approver_mapping
        FOR EACH ROW
        EXECUTE FUNCTION fn_question_approver_mapping_audit();
END IF;
END$$;


/* 9️⃣ EXPERT_REVIEWS */
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_trigger
        WHERE tgname = 'trg_expert_reviews_audit'
        AND tgrelid = 'expert_reviews'::regclass
    ) THEN
CREATE TRIGGER trg_expert_reviews_audit
    AFTER UPDATE OR DELETE ON expert_reviews
        FOR EACH ROW
        EXECUTE FUNCTION fn_expert_reviews_audit();
END IF;
END$$;


/* 🔟 ADMIN_DECISIONS */
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_trigger
        WHERE tgname = 'trg_admin_decisions_audit'
        AND tgrelid = 'admin_decisions'::regclass
    ) THEN
CREATE TRIGGER trg_admin_decisions_audit
    AFTER UPDATE OR DELETE ON admin_decisions
        FOR EACH ROW
        EXECUTE FUNCTION fn_admin_decisions_audit();
END IF;
END$$;


/* 1️⃣1️⃣ CONTESTS */
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_trigger
        WHERE tgname = 'trg_contests_audit'
        AND tgrelid = 'contests'::regclass
    ) THEN
CREATE TRIGGER trg_contests_audit
    AFTER UPDATE OR DELETE ON contests
        FOR EACH ROW
        EXECUTE FUNCTION fn_contests_audit();
END IF;
END$$;


/* 1️⃣2️⃣ CONTEST_FILES */
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_trigger
        WHERE tgname = 'trg_contest_files_audit'
        AND tgrelid = 'contest_files'::regclass
    ) THEN
CREATE TRIGGER trg_contest_files_audit
    AFTER UPDATE OR DELETE ON contest_files
        FOR EACH ROW
        EXECUTE FUNCTION fn_contest_files_audit();
END IF;
END$$;


/* 1️⃣3️⃣ FINAL_SUBMISSIONS */
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_trigger
        WHERE tgname = 'trg_final_submissions_audit'
        AND tgrelid = 'final_submissions'::regclass
    ) THEN
CREATE TRIGGER trg_final_submissions_audit
    AFTER UPDATE OR DELETE ON final_submissions
        FOR EACH ROW
        EXECUTE FUNCTION fn_final_submissions_audit();
END IF;
END$$;


/* 1️⃣4️⃣ ADMIN_TO_EXAM */
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_trigger
        WHERE tgname = 'trg_admin_to_exam_audit'
        AND tgrelid = 'admin_to_exam'::regclass
    ) THEN
CREATE TRIGGER trg_admin_to_exam_audit
    AFTER UPDATE OR DELETE ON admin_to_exam
        FOR EACH ROW
        EXECUTE FUNCTION fn_admin_to_exam_audit();
END IF;
END$$;


/* 1️⃣5️⃣ RESOLUTIONS */
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_trigger
        WHERE tgname = 'trg_resolutions_audit'
        AND tgrelid = 'resolutions'::regclass
    ) THEN
CREATE TRIGGER trg_resolutions_audit
    AFTER UPDATE OR DELETE ON resolutions
        FOR EACH ROW
        EXECUTE FUNCTION fn_resolutions_audit();
END IF;
END$$;