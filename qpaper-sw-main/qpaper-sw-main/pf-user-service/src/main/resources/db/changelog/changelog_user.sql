--liquibase formatted sql

--changeset jogeswar_user:1 dbms:postgresql

CREATE TABLE IF NOT EXISTS public.pf_user
(
    uuid uuid NOT NULL,
    first_name character varying(255) NOT NULL,
    middle_name character varying(255),
    last_name character varying(255),
    phone_no character varying(255),
    alt_phone_no character varying(255),
    aadhaar_number character varying(64),
    pan_number character varying(64),
    username character varying(255) NOT NULL,
    password character varying(255) NOT NULL,
    email_id character varying(255) NOT NULL,
    createdby character varying(255) ,
    createdtime bigint,
    lastmodifiedby character varying(255) ,
    lastmodifiedtime bigint,
    is_Deleted BOOLEAN DEFAULT FALSE,
    deleted_At TIMESTAMP,
    failed_Attempts INT DEFAULT 0,
    is_locked BOOLEAN DEFAULT FALSE,
    unlocked_at TIMESTAMP,
    unlocked_by character varying(255),
    locked_by character varying(255),
    locked_at TIMESTAMP,
    organisation character varying(50),
    designation character varying(50),
    status character varying(50),
    gender character varying(5),
    address1 character varying(255),
    address2 character varying(255),
    city character varying(255),
    state character varying(50),
    zip character varying(50),
    picture character varying(255),
    user_status_note character varying(255),
    active BOOLEAN DEFAULT FALSE,
    attribute_usertype character varying(25),
    attribute2 character varying(25),
    attribute3 character varying(25),
    pwd_reset_by_admin BOOLEAN,
    pass_change_required BOOLEAN DEFAULT TRUE,
    CONSTRAINT pf_user_pkey PRIMARY KEY (uuid),
    CONSTRAINT pf_user_username UNIQUE (username),
    CONSTRAINT pf_user_ph_no UNIQUE (phone_no),
    CONSTRAINT pf_user_email_id UNIQUE (email_id),
    CONSTRAINT pf_aadhaar_number UNIQUE (aadhaar_number),
    CONSTRAINT pf_pan_number UNIQUE (pan_number)

)

--changeset jogeswar_user:2 dbms:postgresql
CREATE TABLE IF NOT EXISTS public.pf_user2role_map
(
    uuid uuid NOT NULL,
    user_uuid uuid,
    role_id character varying(256),
    CONSTRAINT user2role_pkey PRIMARY KEY (uuid),
    CONSTRAINT fk_role FOREIGN KEY (role_id)
        REFERENCES public.pf_role (id) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE CASCADE
        NOT VALID,
    CONSTRAINT fk_user FOREIGN KEY (user_uuid)
        REFERENCES public.pf_user (uuid) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE CASCADE
        NOT VALID
)

--changeset jogeswar_user:3 dbms:postgresql
CREATE TABLE IF NOT EXISTS public.pf_user2tenant_map
(
    uuid uuid NOT NULL,
    user_uuid uuid,
    tenant_id character varying(256),
    CONSTRAINT user2tenant_pkey PRIMARY KEY (uuid),
    CONSTRAINT tenant_uuid FOREIGN KEY (tenant_id)
        REFERENCES public.pf_tenant (id) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE CASCADE
        NOT VALID,
    CONSTRAINT user_uuid FOREIGN KEY (user_uuid)
        REFERENCES public.pf_user (uuid) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE CASCADE
        NOT VALID
)

--changeset jogeswar_user:4 dbms:postgresql

-- Index on UUID column
CREATE INDEX IF NOT EXISTS idx_user_uuid ON pf_user (uuid);

-- Indexes on name columns
CREATE INDEX IF NOT EXISTS idx_user_first_name ON pf_user (first_name);
CREATE INDEX IF NOT EXISTS idx_user_middle_name ON pf_user (middle_name);
CREATE INDEX IF NOT EXISTS idx_user_last_name ON pf_user (last_name);

-- Indexes on phone number columns
CREATE INDEX IF NOT EXISTS idx_user_phone_no ON pf_user (phone_no);
CREATE INDEX IF NOT EXISTS idx_user_alt_phone_no ON pf_user (alt_phone_no);

-- Indexes on email and username columns
CREATE INDEX IF NOT EXISTS idx_user_email_id ON pf_user (email_id);
CREATE INDEX IF NOT EXISTS idx_user_username ON pf_user (username);

--changeset vipin:5 dbms:postgresql
CREATE INDEX IF NOT EXISTS idx_aadhaar_number ON pf_user (aadhaar_number);
CREATE INDEX IF NOT EXISTS idx_pan_number ON pf_user (pan_number);