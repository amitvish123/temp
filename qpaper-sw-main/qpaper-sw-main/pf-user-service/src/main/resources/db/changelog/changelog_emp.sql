--liquibase formatted sql

--changeset jogeswar_emp:1 dbms:postgresql
CREATE TABLE IF NOT EXISTS census_emp_enumblock_allotment(
   uuid UUID PRIMARY KEY,
   user_uuid UUID,
   lgd_code character varying(10),
   createdby character varying(256),
   lastmodifiedby character varying(256),
   createdtime bigint,
   lastmodifiedtime bigint,
   CONSTRAINT user_uuid FOREIGN KEY (user_uuid)
        REFERENCES public.pf_user (uuid) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE CASCADE
        NOT VALID 
)


--changeset jogeswar_emp:2 dbms:postgresql
-- For census_emp_enumblock_allotment table
CREATE INDEX idx_lgd_code ON census_emp_enumblock_allotment (lgd_code);

--changeset jogeswar_emp:3 dbms:postgresql
CREATE INDEX idx_useruuid ON census_emp_enumblock_allotment (user_uuid);