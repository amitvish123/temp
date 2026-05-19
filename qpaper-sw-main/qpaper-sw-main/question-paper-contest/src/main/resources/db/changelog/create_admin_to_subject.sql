--liquibase formatted sql

/* ============================================================
   ADMIN_TO_SUBJECT
   One admin per subject. Mirrors admin_to_exam audit pattern.
   ============================================================ */

--changeset upsc:admin-to-subject-1
CREATE TABLE IF NOT EXISTS admin_to_subject (
    id BIGSERIAL PRIMARY KEY,
    subject_id BIGINT NOT NULL,
    admin_uuid VARCHAR(36) NOT NULL,
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    CONSTRAINT fk_admin_subject
        FOREIGN KEY (subject_id)
        REFERENCES subjects(id)
        ON DELETE CASCADE,
    CONSTRAINT uk_admin_subject UNIQUE (subject_id)
);
--rollback DROP TABLE IF EXISTS admin_to_subject CASCADE;

CREATE INDEX IF NOT EXISTS idx_admin_subject
    ON admin_to_subject (subject_id);


/* ============================================================
   ADMIN_TO_SUBJECT_AUDIT
   ============================================================ */

--changeset upsc:admin-to-subject-audit-1
CREATE TABLE IF NOT EXISTS admin_to_subject_audit (
    id BIGINT,
    subject_id BIGINT,
    admin_uuid VARCHAR(36),
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP,
    rev_id INTEGER,
    action_type VARCHAR(10) NOT NULL CHECK (action_type IN ('UPDATE','DELETE')),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_admin_to_subject_audit_id_rev
    ON admin_to_subject_audit (id, rev_id);

CREATE INDEX IF NOT EXISTS brin_admin_to_subject_audit_changed_at
    ON admin_to_subject_audit USING BRIN (changed_at)
    WITH (pages_per_range = 128);


/* ============================================================
   AUDIT FUNCTION
   ============================================================ */

--changeset upsc:admin-to-subject-fn-1 runOnChange:true splitStatements:false
CREATE OR REPLACE FUNCTION fn_admin_to_subject_audit()
RETURNS TRIGGER AS $$
BEGIN
    INSERT INTO admin_to_subject_audit (
        id, subject_id, admin_uuid,
        created_by, created_at,
        updated_by, updated_at,
        rev_id, action_type, changed_at
    )
    VALUES (
        OLD.id, OLD.subject_id, OLD.admin_uuid,
        OLD.created_by, OLD.created_at,
        OLD.updated_by, OLD.updated_at,
        OLD.rev_id, TG_OP, CURRENT_TIMESTAMP
    );
    RETURN OLD;
END;
$$ LANGUAGE plpgsql;


/* ============================================================
   AUDIT TRIGGER
   ============================================================ */

--changeset upsc:admin-to-subject-trg-1 splitStatements:false
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_trigger
        WHERE tgname = 'trg_admin_to_subject_audit'
          AND tgrelid = 'admin_to_subject'::regclass
    ) THEN
        CREATE TRIGGER trg_admin_to_subject_audit
            AFTER UPDATE OR DELETE ON admin_to_subject
            FOR EACH ROW
            EXECUTE FUNCTION fn_admin_to_subject_audit();
    END IF;
END$$;
