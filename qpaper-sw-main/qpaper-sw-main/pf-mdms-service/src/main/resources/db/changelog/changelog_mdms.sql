--liquibase formatted sql

--changeset jogeswar_mdms:1 dbms:postgresql

CREATE TABLE IF NOT EXISTS pf_tenant(
   id character varying(256) PRIMARY KEY,
   name character varying(256),
   description character varying(256),
   code character varying(25),
   createdby character varying(256),
   lastmodifiedby character varying(256),
   createdtime bigint,
   lastmodifiedtime bigint,
   CONSTRAINT pf_tenant_unique_code UNIQUE (code)
);

--changeset sumanth_mdms:1 dbms:postgresql
CREATE EXTENSION IF NOT EXISTS pg_trgm;

--changeset sumanth_mdms:2 dbms:postgresql
CREATE INDEX IF NOT EXISTS idx_tenant_trgm
ON public.pf_tenant USING gin (name gin_trgm_ops);

--changeset jogeswar_mdms:2 dbms:postgresql

CREATE TABLE IF NOT EXISTS pf_role
(
   id character varying(256) PRIMARY KEY,
   name character varying(256),
   description character varying(256),
   type character varying(256),
   parentrole character varying(256),
   createdby character varying(256),
   lastmodifiedby character varying(256),
   createdtime bigint,
   lastmodifiedtime bigint,
   CONSTRAINT roleparent FOREIGN KEY (parentrole)
        REFERENCES public.pf_role (id) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

--changeset jogeswar_mdms:3 dbms:postgresql

CREATE TABLE IF NOT EXISTS pf_tenant2role_map
(
   uuid UUID PRIMARY KEY,
   pf_tenant_id character varying(256),
   pf_role_id character varying(256),
   CONSTRAINT tenantmap FOREIGN KEY (pf_tenant_id)
        REFERENCES public.pf_tenant (id) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE CASCADE,
   CONSTRAINT rolemap FOREIGN KEY (pf_role_id)
        REFERENCES public.pf_role (id) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

--changeset jogeswar_mdms:4 dbms:postgresql

CREATE TABLE IF NOT EXISTS pf_tenant2tenant_map
(
   uuid UUID PRIMARY KEY,
   pf_tenant_id_child character varying(256),
   pf_tenant_id_parent character varying(256),
   CONSTRAINT tenantchild FOREIGN KEY (pf_tenant_id_child)
        REFERENCES public.pf_tenant (id) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE CASCADE,
   CONSTRAINT tenantparent FOREIGN KEY (pf_tenant_id_parent)
        REFERENCES public.pf_tenant (id) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

--changeset jogeswar_mdms:5 dbms:postgresql

CREATE TABLE IF NOT EXISTS pf_resource(
   id VARCHAR(255) PRIMARY KEY,
   altName character varying(256),
   displayname character varying(100),
   path character varying(256),
   type character varying(256),
   orderno character varying(256),
   enabled boolean DEFAULT TRUE,
   icon character varying(256),
   link VARCHAR(255),
   apiEndpoint VARCHAR(255),
   createdby character varying(256),
   lastmodifiedby character varying(256),
   createdtime bigint,
   lastmodifiedtime bigint 
);

--changeset jogeswar_mdms:6 dbms:postgresql

CREATE TABLE IF NOT EXISTS pf_resource_access(
   uuid UUID PRIMARY KEY,
   pf_role_id character varying(256),
   pf_resource_id character varying(256),
   createdby character varying(256),
   lastmodifiedby character varying(256),
   createdtime bigint,
   lastmodifiedtime bigint,
   CONSTRAINT fk_pf_role FOREIGN KEY (pf_role_id)
        REFERENCES public.pf_role (id) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE CASCADE,
   CONSTRAINT fk_pf_resource FOREIGN KEY (pf_resource_id)
        REFERENCES public.pf_resource (id) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

--changeset jogeswar_mdms:7 dbms:postgresql

CREATE TABLE IF NOT EXISTS pf_module
(
    id character varying(100) PRIMARY KEY,
    description character varying(256),
    enabled boolean DEFAULT TRUE,
    createdby character varying(256),
    lastmodifiedby character varying(256),
    createdtime bigint,
    lastmodifiedtime bigint
);

--changeset jogeswar_mdms:8 dbms:postgresql

CREATE TABLE IF NOT EXISTS pf_module2tenant_map
(
   uuid UUID PRIMARY KEY,
   pf_module_id character varying(256),
   pf_tenant_id character varying(256),
   enabled boolean,
   createdby character varying(256),
   lastmodifiedby character varying(256),
   createdtime bigint,
   lastmodifiedtime bigint,
   CONSTRAINT module FOREIGN KEY (pf_module_id)
        REFERENCES public.pf_module (id) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE CASCADE,
   CONSTRAINT tenant FOREIGN KEY (pf_tenant_id)
        REFERENCES public.pf_tenant (id) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

--changeset jogeswar_mdms:9 dbms:postgresql

CREATE TABLE IF NOT EXISTS pf_mdms2 (
    id VARCHAR(250) PRIMARY KEY,          -- e.g., 'abcd', 'abcd.a', 'abcd.b.c'
    name VARCHAR(50) NOT NULL,            -- Human-friendly name for directory/file
    parent_id VARCHAR(250),               -- e.g., parent of 'abcd.a' is 'abcd'
    is_directory BOOLEAN NOT NULL,        -- TRUE if directory, FALSE if file
    json_data JSONB,                      -- Null for directories; holds content for files
    created_at TIMESTAMP DEFAULT now(),   -- Optional metadata
    updated_at TIMESTAMP DEFAULT now(),   -- Optional metadata
    CHECK (is_directory OR json_data IS NOT NULL) -- Files must have JSON
);

--changeset srikanthv_mdms:1 dbms:postgresql

-- Index on ID column
CREATE INDEX IF NOT EXISTS idx_tenant_id ON pf_tenant (id);

CREATE INDEX IF NOT EXISTS idx_role_id ON pf_role (id);

CREATE INDEX IF NOT EXISTS idx_module_id ON pf_module (id);

CREATE INDEX IF NOT EXISTS idx_resource_id ON pf_resource (id);

CREATE INDEX IF NOT EXISTS idx_resource_access_id ON pf_resource_access (uuid);

--changeset jogeswar_mdms:10 dbms:postgresql
CREATE TABLE IF NOT EXISTS pf_department
(
   id character varying(256) PRIMARY KEY,
   description character varying(256),
   parent_tenant_role character varying(256),
   createdby character varying(256),
   lastmodifiedby character varying(256),
   createdtime bigint,
   lastmodifiedtime bigint,
   CONSTRAINT parent_tenant_role FOREIGN KEY (parent_tenant_role)
        REFERENCES public.pf_role (id) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_department_id ON pf_department (id);

--changeset jogeswar_mdms:11 dbms:postgresql
-- Indexes for pf_role
CREATE INDEX IF NOT EXISTS idx_role_parentrole ON pf_role(parentrole);
CREATE INDEX IF NOT EXISTS idx_role_name_upper ON pf_role(UPPER(name));

-- Index for pf_tenant
CREATE INDEX IF NOT EXISTS idx_tenant_name ON pf_tenant(name);

-- Indexes for pf_tenant2role_map
CREATE INDEX IF NOT EXISTS idx_tenant2role_tenant ON pf_tenant2role_map(pf_tenant_id);
CREATE INDEX IF NOT EXISTS idx_tenant2role_role ON pf_tenant2role_map(pf_role_id);

-- Indexes for pf_tenant2tenant_map
CREATE INDEX IF NOT EXISTS idx_t2t_child ON pf_tenant2tenant_map(pf_tenant_id_child);
CREATE INDEX IF NOT EXISTS idx_t2t_parent ON pf_tenant2tenant_map(pf_tenant_id_parent);

-- Indexes for pf_resource
CREATE INDEX IF NOT EXISTS idx_resource_api_endpoint ON pf_resource(apiEndpoint);
CREATE INDEX IF NOT EXISTS idx_resource_orderno ON pf_resource(orderno);
CREATE INDEX IF NOT EXISTS idx_resource_path ON pf_resource(path);
CREATE INDEX IF NOT EXISTS idx_resource_type ON pf_resource(type);
CREATE INDEX IF NOT EXISTS idx_resource_displayname ON pf_resource(displayname);

-- Indexes for pf_resource_access
CREATE INDEX IF NOT EXISTS idx_resource_access_role ON pf_resource_access(pf_role_id);
CREATE INDEX IF NOT EXISTS idx_resource_access_resource ON pf_resource_access(pf_resource_id);

-- Indexes for pf_module2tenant_map
CREATE INDEX IF NOT EXISTS idx_m2t_module ON pf_module2tenant_map(pf_module_id);
CREATE INDEX IF NOT EXISTS idx_m2t_tenant ON pf_module2tenant_map(pf_tenant_id);

--changeset kausthub-rao-mohite:12 dbms:postgresql

--Indexing on tenant_id and role_id
CREATE INDEX IF NOT EXISTS idx_tenant2role_tenant_role
  ON pf_tenant2role_map(pf_tenant_id, pf_role_id);