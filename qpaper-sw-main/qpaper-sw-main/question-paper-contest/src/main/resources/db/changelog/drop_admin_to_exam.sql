--liquibase formatted sql

/* ============================================================
   Drop obsolete ADMIN_TO_EXAM table + audit + function + trigger.
   Replaced by admin_to_subject (one admin per subject).
   ============================================================ */

--changeset upsc:drop-admin-to-exam-trigger splitStatements:false
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM pg_trigger WHERE tgname = 'trg_admin_to_exam_audit'
    ) THEN
        EXECUTE 'DROP TRIGGER trg_admin_to_exam_audit ON admin_to_exam';
    END IF;
END$$;

--changeset upsc:drop-admin-to-exam-function
DROP FUNCTION IF EXISTS fn_admin_to_exam_audit();

--changeset upsc:drop-admin-to-exam-audit
DROP TABLE IF EXISTS admin_to_exam_audit;

--changeset upsc:drop-admin-to-exam-table
DROP TABLE IF EXISTS admin_to_exam;
