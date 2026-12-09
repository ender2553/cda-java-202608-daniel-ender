-- =====================================================================
-- 00-database-setup.sql          PeerPay (the same file in every snapshot)
-- Run as:       postgres (the superuser), in the Query Tool of pgAdmin
-- Connected to: the peerpay_demo database (right-click it, Query Tool)
-- Run it:       open the whole file, press F5 (Execute script)
--
-- Before this file you created, in pgAdmin dialogs:
--   * role peerpay_owner  (Can login: Yes, everything else No)
--   * role peerpay_app    (Can login: Yes, everything else No)
--   * database peerpay_demo, Owner: peerpay_owner
-- This file CHECKS that, stops with a plain message if something is
-- wrong, and then does the two things a dialog cannot do for you:
--   1. nobody except the two roles may connect to the database,
--   2. the app role works in UTC.
--
-- Nothing here is a password and nothing here needs editing.
-- Safe to run again.
-- =====================================================================

DO $$
DECLARE
  db       text := current_database();
  r        record;
  db_owner text;
BEGIN
  IF db !~ '^peerpay_[a-z0-9_]+$' THEN
    RAISE EXCEPTION 'You are connected to database "%". Right-click peerpay_demo in pgAdmin and open the Query Tool from there.', db;
  END IF;

  IF NOT (SELECT rolsuper FROM pg_roles WHERE rolname = current_user) THEN
    RAISE EXCEPTION 'You are connected as "%", not as the postgres superuser. Use the pgAdmin server connection you made for postgres.', current_user;
  END IF;

  FOR r IN SELECT n AS name FROM unnest(ARRAY['peerpay_owner', 'peerpay_app']) AS n LOOP
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = r.name) THEN
      RAISE EXCEPTION 'Role % does not exist. Create it with the pgAdmin Login/Group Role dialog (see the README).', r.name;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles
                WHERE rolname = r.name
                  AND (rolsuper OR rolcreatedb OR rolcreaterole OR NOT rolcanlogin)) THEN
      RAISE EXCEPTION 'Role % must have Can login = Yes and Superuser, Create roles, Create databases = No. Fix it in its pgAdmin Properties dialog.', r.name;
    END IF;
  END LOOP;

  SELECT pg_get_userbyid(datdba) INTO db_owner FROM pg_database WHERE datname = db;
  IF db_owner IS DISTINCT FROM 'peerpay_owner' THEN
    RAISE EXCEPTION 'Database % is owned by "%". Its owner must be peerpay_owner (change it in the database Properties dialog, or delete and recreate the database).', db, db_owner;
  END IF;

  -- FR-02: by default every role may CONNECT to every database (PUBLIC).
  -- Remove that, then allow only our two roles. The database name comes from
  -- current_database() and is quoted by %I, so this file works for any peerpay_* database.
  EXECUTE format('REVOKE CONNECT ON DATABASE %I FROM PUBLIC', db);
  EXECUTE format('GRANT CONNECT ON DATABASE %I TO peerpay_owner, peerpay_app', db);
END
$$;

-- NFR-11: every timestamp is read and written as UTC for the app role.
ALTER ROLE peerpay_app SET timezone = 'UTC';

-- The grid below is what you should see: two login roles, no special powers.
SELECT rolname AS role,
       rolcanlogin AS can_login,
       rolsuper AS superuser,
       rolcreaterole AS create_roles,
       rolcreatedb AS create_databases,
       current_database() AS in_database
  FROM pg_roles
 WHERE rolname IN ('peerpay_owner', 'peerpay_app')
 ORDER BY rolname;
