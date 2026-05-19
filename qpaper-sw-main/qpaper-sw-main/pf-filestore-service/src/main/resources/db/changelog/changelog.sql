--liquibase formatted sql


--changeset filestore:1 dbms:postgresql

CREATE TABLE IF NOT EXISTS public.pf_filestore_dtls
(
    uuid uuid NOT NULL,
    filename character varying(64) NOT NULL,
    tenantid character varying(256),
    moduleid character varying(256),
    accesstype character varying(16) NOT NULL,
    reason character varying(300) ,
    applicationno character varying(64) ,
    bucketname character varying(64) NOT NULL,
    filepath character varying(128),
    user_id_master_qn_code VARCHAR(255),
    file_count INTEGER default 1,
	createdby character varying(256) NOT NULL,
	lastmodifiedby character varying(256),
	createdtime bigint NOT NULL,
	lastmodifiedtime bigint ,
    CONSTRAINT pf_filestore_dtls_pkey PRIMARY KEY (uuid)
)

--changeset filestore:2 dbms:postgresql

CREATE TABLE IF NOT EXISTS public.pf_filestore_acs_tenantrole
(
    uuid uuid NOT NULL,
    tenantroleid character varying(256) NOT NULL,
    filestoreid uuid NOT NULL,
    CONSTRAINT pf_filestore_acs_tenants_pkey PRIMARY KEY (uuid),
--	CONSTRAINT pf_filestore_acs_tenants_fkey1 FOREIGN KEY (tenantroleid)
--        REFERENCES public.pf_tenant (id) MATCH SIMPLE
--        ON UPDATE NO ACTION
--        ON DELETE NO ACTION
--        NOT VALID,
    CONSTRAINT pf_filestore_acs_tenants_fkey2 FOREIGN KEY (filestoreid)
        REFERENCES public.pf_filestore_dtls (uuid) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE NO ACTION
        NOT VALID
)

--changeset filestore:3 dbms:postgresql

CREATE TABLE IF NOT EXISTS public.pf_filestore_acs_userinstance
(
    uuid uuid NOT NULL,
    userinstanceid uuid NOT NULL,
    filestoreid uuid NOT NULL,
    CONSTRAINT pf_filestore_acs_userinstance_pkey PRIMARY KEY (uuid),
--	CONSTRAINT pf_filestore_acs_userinstance_fkey1 FOREIGN KEY (userinstanceid)
--        REFERENCES public.pf_user (uuid) MATCH SIMPLE
--        ON UPDATE NO ACTION
--        ON DELETE NO ACTION
--        NOT VALID,
    CONSTRAINT pf_filestore_acs_userinstance_fkey2 FOREIGN KEY (filestoreid)
        REFERENCES public.pf_filestore_dtls (uuid) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE NO ACTION
        NOT VALID
)


--changeset filestore:4 dbms:postgresql

CREATE TABLE IF NOT EXISTS public.pf_filestore_acs_tenant_user_roles
(
    uuid uuid NOT NULL,
    tenantid character varying(256) NOT NULL,
    roleid character varying(256) NOT NULL,
    filestoreid uuid NOT NULL,
    CONSTRAINT pf_filestore_acs_tenant_user_roles_pkey PRIMARY KEY (uuid),
--	CONSTRAINT pf_filestore_acs_roles_fkey1 FOREIGN KEY (roleid)
--        REFERENCES public.pf_role (id) MATCH SIMPLE
--        ON UPDATE NO ACTION
--        ON DELETE NO ACTION
--        NOT VALID,
    CONSTRAINT pf_filestore_acs_tenant_user_roles_fkey2 FOREIGN KEY (filestoreid)
        REFERENCES public.pf_filestore_dtls (uuid) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE NO ACTION
        NOT VALID
)

--changeset filestore:5 dbms:postgresql

-- Index on UUID column
CREATE INDEX IF NOT EXISTS idx_filestore_dtls_uuid ON pf_filestore_dtls (uuid);

CREATE INDEX IF NOT EXISTS idx_filestore_acs_tenantrole_id ON pf_filestore_acs_tenantrole (uuid);

CREATE INDEX IF NOT EXISTS idx_filestore_acs_userinstance_id ON pf_filestore_acs_userinstance (uuid);

CREATE INDEX IF NOT EXISTS idx_filestore_acs_tenant_user_roles_id ON pf_filestore_acs_tenant_user_roles (uuid);

--changeset filestore:6 dbms:postgresql context:indexes

-- pf_filestore_dtls
CREATE INDEX IF NOT EXISTS idx_filestore_dtls_tenantid ON pf_filestore_dtls (tenantid);
CREATE INDEX IF NOT EXISTS idx_filestore_dtls_moduleid ON pf_filestore_dtls (moduleid);
CREATE INDEX IF NOT EXISTS idx_filestore_dtls_filename ON pf_filestore_dtls (filename);
CREATE INDEX IF NOT EXISTS idx_filestore_dtls_applicationno ON pf_filestore_dtls (applicationno);
CREATE INDEX IF NOT EXISTS idx_filestore_dtls_bucketname ON pf_filestore_dtls (bucketname);
CREATE INDEX IF NOT EXISTS idx_filestore_dtls_createdby ON pf_filestore_dtls (createdby);

-- pf_filestore_acs_tenantrole
CREATE INDEX IF NOT EXISTS idx_filestore_acs_tenantrole_tenantroleid ON pf_filestore_acs_tenantrole (tenantroleid);
CREATE INDEX IF NOT EXISTS idx_filestore_acs_tenantrole_filestoreid ON pf_filestore_acs_tenantrole (filestoreid);

-- pf_filestore_acs_userinstance
CREATE INDEX IF NOT EXISTS idx_filestore_acs_userinstance_userinstanceid ON pf_filestore_acs_userinstance (userinstanceid);
CREATE INDEX IF NOT EXISTS idx_filestore_acs_userinstance_filestoreid ON pf_filestore_acs_userinstance (filestoreid);

-- pf_filestore_acs_tenant_user_roles
CREATE INDEX IF NOT EXISTS idx_filestore_acs_tenant_user_roles_tenantid ON pf_filestore_acs_tenant_user_roles (tenantid);
CREATE INDEX IF NOT EXISTS idx_filestore_acs_tenant_user_roles_roleid ON pf_filestore_acs_tenant_user_roles (roleid);
CREATE INDEX IF NOT EXISTS idx_filestore_acs_tenant_user_roles_filestoreid ON pf_filestore_acs_tenant_user_roles (filestoreid);