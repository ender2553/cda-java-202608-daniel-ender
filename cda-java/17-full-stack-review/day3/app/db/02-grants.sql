SET ROLE peerpay_owner;
-- =====================================================================
-- 02-grants.sql                  PeerPay (the same file in every snapshot)
-- Run as:       postgres, acting as peerpay_owner (line 1 does that)
-- Connected to: the peerpay_demo database. Run the whole file with F5.
-- Purpose:      give the application role (peerpay_app) the FINAL
--               privileges for all three days, and nothing more.
--               Least privilege: FR-02 / NFR-01.
--
-- Threat: SQL injection or any app compromise. The attacker gets only
-- what peerpay_app can do, so we make that as small as possible.
--
-- Rules of thumb:
--   * No DDL      (cannot DROP / ALTER / CREATE anything)
--   * No DELETE, TRUNCATE, REFERENCES or TRIGGER on any table
--   * UPDATE only on named columns, and never on role, handle, email,
--     password_hash or anything in the ledger
--   * The audit log gets SELECT and INSERT only (append-only)
--   * No sequence grants (identity columns do not need them for INSERT)
--
-- The "First used" day is when the Java code starts needing the privilege.
-- It is granted now so the database is built once (no work on Days 2 and 3).
-- =====================================================================

SET search_path TO peerpay;

-- Start from a clean slate: nobody but the owner gets anything by default.
REVOKE ALL ON SCHEMA peerpay FROM PUBLIC;
REVOKE ALL ON ALL TABLES IN SCHEMA peerpay FROM PUBLIC;

-- D1. USAGE lets the role "see inside" the schema. It does NOT include
-- CREATE, so the app cannot add tables or functions (no DDL).
GRANT USAGE ON SCHEMA peerpay TO peerpay_app;

-- D1. Register creates a user and reads it back. SELECT is column-level:
-- every column EXCEPT password_hash and the lockout columns, which are
-- granted separately below.
GRANT SELECT (id, handle, first_name, last_name, email, role, frozen, created_at)
    ON app_user TO peerpay_app;
GRANT INSERT ON app_user TO peerpay_app;

-- D2. Login compares the password hash, and the lockout logic reads the
-- counter and the lock time. last_failed_at is deliberately NOT here: the app
-- only writes it, nothing reads it, so a SELECT would be unused privilege.
-- It is also why SELECT * on app_user stays denied.
GRANT SELECT (password_hash, failed_login_count, locked_until)
    ON app_user TO peerpay_app;

-- D2. Lockout: three columns, changed by one atomic UPDATE.
GRANT UPDATE (failed_login_count, locked_until, last_failed_at)
    ON app_user TO peerpay_app;

-- D3. Freeze / unfreeze (admin). Still no UPDATE on role, handle, email or
-- password_hash: a SQL-injection or logic bug cannot promote a user.
GRANT UPDATE (frozen) ON app_user TO peerpay_app;

-- D1. Register creates the account row. D3: balance changes.
-- UPDATE (balance) also makes SELECT ... FOR UPDATE legal (row locks).
GRANT SELECT, INSERT ON account TO peerpay_app;
GRANT UPDATE (balance) ON account TO peerpay_app;

-- D1. FR-02 / FR-28 / NFR-12: the audit log is APPEND-ONLY.
-- INSERT and SELECT, and nothing else. UPDATE and DELETE on this table
-- fail with "permission denied", so a compromised app cannot erase its
-- tracks. (Do not widen this grant.)
GRANT SELECT, INSERT ON audit_event TO peerpay_app;

-- D3. Ledger rows are written once and never edited.
GRANT SELECT, INSERT ON ledger_transaction TO peerpay_app;

-- D3. A request changes state (accept, decline, cancel) but nothing else.
GRANT SELECT, INSERT ON money_request TO peerpay_app;
GRANT UPDATE (status, updated_at) ON money_request TO peerpay_app;

-- D3. Claim a key first, link it to the transaction afterwards.
GRANT SELECT, INSERT ON idempotency_key TO peerpay_app;
GRANT UPDATE (transaction_id) ON idempotency_key TO peerpay_app;

RESET search_path;
RESET ROLE;

-- The grid below lists what peerpay_app can do, table by table.
-- "whole table" = every column. "only these columns" = column-level grants.
-- Compare it with the table in the README. Nothing says DELETE or TRUNCATE.
SELECT c.relname AS table_name,
       coalesce((SELECT string_agg(p, ', ' ORDER BY p)
                   FROM unnest(ARRAY['SELECT', 'INSERT', 'UPDATE', 'DELETE', 'TRUNCATE', 'REFERENCES', 'TRIGGER']) AS p
                  WHERE has_table_privilege('peerpay_app', c.oid, p)), '-') AS whole_table,
       coalesce((SELECT string_agg(q.priv || ' (' || q.cols || ')', '; ' ORDER BY q.priv)
                   FROM (SELECT v.priv, string_agg(a.attname, ', ' ORDER BY a.attnum) AS cols
                           FROM unnest(ARRAY['SELECT', 'INSERT', 'UPDATE', 'REFERENCES']) AS v(priv)
                           JOIN pg_attribute a
                             ON a.attrelid = c.oid AND a.attnum > 0 AND NOT a.attisdropped
                            AND has_column_privilege('peerpay_app', c.oid, a.attnum, v.priv)
                            AND NOT has_table_privilege('peerpay_app', c.oid, v.priv)
                          GROUP BY v.priv) AS q), '-') AS only_these_columns
  FROM pg_class c
  JOIN pg_namespace n ON n.oid = c.relnamespace
 WHERE n.nspname = 'peerpay' AND c.relkind = 'r'
 ORDER BY c.relname;
