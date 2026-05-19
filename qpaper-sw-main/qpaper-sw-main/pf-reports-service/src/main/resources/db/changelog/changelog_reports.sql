--liquibase formatted sql

--changeset sumanth_reports:1 dbms:postgresql
CREATE TABLE IF NOT EXISTS pf_sample_report (
    id SERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    value INTEGER NOT NULL
);

--changeset sumanth_reports:2 dbms:postgresql
INSERT INTO pf_sample_report (id, name, value) VALUES
    (1, 'Report A', 100),
    (2, 'Report B', 200),
    (3, 'Report C', 300),
    (4, 'Report D', 400),
    (5, 'Report E', 500);

--changeset sumanth_reports:3 dbms:postgresql
-- Insert 95 more datapoints dynamically
DO '
BEGIN
    FOR i IN 6..100 LOOP
        INSERT INTO pf_sample_report (id, name, value)
        VALUES (i, ''Report '' || i, i * 100);
    END LOOP;
END;
';

