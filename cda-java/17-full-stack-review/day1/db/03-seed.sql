SET ROLE peerpay_owner;
-- =====================================================================
-- 03-seed.sql                    PeerPay (the same file in every snapshot)
-- Run as:       postgres, acting as peerpay_owner (line 1 does that)
-- Connected to: the peerpay_demo database. Run the whole file with F5.
-- Purpose:      fictional demo users (NFR-14: no real people).
--
-- YOU DO NOT TYPE ANY PASSWORD. The database invents the demo passwords
-- while this file runs and shows them ONCE, in the Messages tab of the
-- pgAdmin Query Tool (next to the Data Output tab). Write them down.
-- They are never stored in plain text, never in this file, never in the
-- query history.
--
-- Seeded:  demo_admin (role ADMIN, deliberately NO account row: admins
--          never hold money, FR-27 / FR-08) and demo_alice, demo_bob,
--          demo_carol, demo_dave (role USER, accounts with balance 0.00).
--          Nobody starts with money. On Day 3 you add funds with top-up.
--
-- Lost the notice? Run this file again: you get new passwords, and
-- balances are not touched.
--
-- Instructor only: to choose a password instead of a random one, run these
-- lines first in the SAME Query Tab (12 or more characters; pgAdmin keeps
-- query text in its history, so use fictional demo values only):
--     SET peerpay.seed_admin_password = '...';
--     SET peerpay.seed_demo_password  = '...';
--
-- Why hash inside the database? The repo must contain no password and no
-- pre-computed hash (FR-08, NFR-04). pgcrypto's crypt() creates a
-- BCrypt hash ($2a$10$...) at setup time.
-- =====================================================================

SET search_path TO peerpay;

-- pgcrypto is a "trusted" extension, and peerpay_owner owns this database,
-- so no superuser is needed. It goes into a THROWAWAY schema that is
-- dropped again at the end.
CREATE SCHEMA seed_tmp;
CREATE EXTENSION pgcrypto SCHEMA seed_tmp;

DO $$
DECLARE
  -- 32 characters with nothing easy to mix up (no 0/O, 1/I), so 256 mod 32 = 0 (no bias).
  alphabet    constant text := 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  admin_pw    text := nullif(current_setting('peerpay.seed_admin_password', true), '');
  demo_pw     text := nullif(current_setting('peerpay.seed_demo_password', true), '');
  admin_shown text;
  demo_shown  text;
  bytes       bytea;
BEGIN
  -- A typed password must meet the app's policy. A random one always does.
  IF admin_pw IS NOT NULL AND char_length(admin_pw) < 12 THEN
    RAISE EXCEPTION 'peerpay.seed_admin_password must be at least 12 characters. Nothing was changed.';
  END IF;
  IF demo_pw IS NOT NULL AND char_length(demo_pw) < 12 THEN
    RAISE EXCEPTION 'peerpay.seed_demo_password must be at least 12 characters. Nothing was changed.';
  END IF;

  IF admin_pw IS NULL THEN
    bytes := seed_tmp.gen_random_bytes(20);
    admin_pw := '';
    FOR i IN 0..19 LOOP
      admin_pw := admin_pw || substr(alphabet, (get_byte(bytes, i) % 32) + 1, 1);
    END LOOP;
    admin_shown := admin_pw;
  ELSE
    admin_shown := '(the one you set; not shown again)';
  END IF;

  IF demo_pw IS NULL THEN
    bytes := seed_tmp.gen_random_bytes(20);
    demo_pw := '';
    FOR i IN 0..19 LOOP
      demo_pw := demo_pw || substr(alphabet, (get_byte(bytes, i) % 32) + 1, 1);
    END LOOP;
    demo_shown := demo_pw;
  ELSE
    demo_shown := '(the one you set; not shown again)';
  END IF;

  -- gen_salt('bf', 10) = BCrypt with cost 10, the same cost the app uses.
  -- Each row gets its own random salt. Upsert by lower(handle): running the
  -- file again only replaces the password hash of these five demo users.
  INSERT INTO app_user (handle, first_name, last_name, email, password_hash, role) VALUES
    ('demo_admin', 'Demo',  'Admin', 'admin@example.test', seed_tmp.crypt(admin_pw, seed_tmp.gen_salt('bf', 10)), 'ADMIN'),
    ('demo_alice', 'Alice', 'Adams', 'alice@example.test', seed_tmp.crypt(demo_pw,  seed_tmp.gen_salt('bf', 10)), 'USER'),
    ('demo_bob',   'Bob',   'Baker', 'bob@example.test',   seed_tmp.crypt(demo_pw,  seed_tmp.gen_salt('bf', 10)), 'USER'),
    ('demo_carol', 'Carol', 'Clark', 'carol@example.test', seed_tmp.crypt(demo_pw,  seed_tmp.gen_salt('bf', 10)), 'USER'),
    ('demo_dave',  'Dave',  'Dixon', 'dave@example.test',  seed_tmp.crypt(demo_pw,  seed_tmp.gen_salt('bf', 10)), 'USER')
  ON CONFLICT (lower(handle)) DO UPDATE SET password_hash = EXCLUDED.password_hash;

  -- Accounts for the four USER rows only (the admin gets none, FR-27).
  -- A second run changes nothing, so a balance is never reset.
  INSERT INTO account (user_id)
  SELECT id FROM app_user
   WHERE lower(handle) IN ('demo_alice', 'demo_bob', 'demo_carol', 'demo_dave')
   ORDER BY id
  ON CONFLICT (user_id) DO NOTHING;

  RAISE NOTICE '------------------------------------------------------------';
  RAISE NOTICE 'DEMO PASSWORDS (shown once, write them down)';
  RAISE NOTICE '  demo_admin                                 : %', admin_shown;
  RAISE NOTICE '  demo_alice, demo_bob, demo_carol, demo_dave: %', demo_shown;
  RAISE NOTICE 'Lost them? Run 03-seed.sql again for new ones.';
  RAISE NOTICE '------------------------------------------------------------';
END
$$;

-- Remove the hashing tools again. Afterwards crypt() does not exist in this
-- database, so even a compromised app role could never call it.
DROP EXTENSION pgcrypto;
DROP SCHEMA seed_tmp;

RESET search_path;
RESET ROLE;

-- The grid below is what you should see: 5 demo users, 4 accounts, all at 0.00.
SELECT u.handle, u.role, a.balance
  FROM peerpay.app_user u
  LEFT JOIN peerpay.account a ON a.user_id = u.id
 WHERE left(lower(u.handle), 5) = 'demo_'
 ORDER BY u.id;
