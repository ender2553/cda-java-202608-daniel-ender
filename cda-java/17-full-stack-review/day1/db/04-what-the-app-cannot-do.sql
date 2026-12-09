-- =====================================================================
-- 04-what-the-app-cannot-do.sql  PeerPay (the same file in every snapshot)
-- A TEACHING file. It is not part of the build: run it any time after 03.
--
-- Run as:       postgres, acting as peerpay_app (the one-line step below)
-- Connected to: the peerpay_demo database
--
-- HOW TO RUN IT: do NOT press F5 on the whole file.
--   1. Select the line  SET ROLE peerpay_app;  and run it (F5).
--   2. Then select ONE statement at a time and run it. Read the result.
--   3. At the end run  RESET ROLE;
--
-- PREDICT each statement before you run it: will it work or be refused?
-- The answers are in the ANSWER KEY at the bottom of this file. Read them
-- only after you have predicted. Nothing here changes data: statements that
-- would change data are refused, or match no row.
--
-- The point: least privilege means the app gets ONLY what its code needs,
-- and nothing that can edit evidence (the audit log, the ledger) or
-- identity (role, password hash). It does not mean "the app reads nothing".
-- =====================================================================

SET ROLE peerpay_app;

-- Who am I now?
SELECT current_user;

-- ---------------------------------------------------------------------
-- A. Reading and the lockout columns
-- ---------------------------------------------------------------------

-- Reading the public columns of users.
SELECT id, handle, first_name, role FROM peerpay.app_user ORDER BY id;

-- Reading the password hash.
SELECT handle, password_hash FROM peerpay.app_user WHERE handle = 'demo_alice';

-- Changing the lockout columns of a handle that does not exist.
UPDATE peerpay.app_user SET failed_login_count = 0, locked_until = NULL, last_failed_at = NULL
 WHERE handle = 'nobody_here';

-- Reading the audit log.
SELECT count(*) FROM peerpay.audit_event;

-- ---------------------------------------------------------------------
-- B. Structure
-- ---------------------------------------------------------------------

-- Dropping a table.
DROP TABLE peerpay.app_user;

-- Creating a table.
CREATE TABLE peerpay.evil (id int);

-- ---------------------------------------------------------------------
-- C. Evidence (the audit log)
-- ---------------------------------------------------------------------

-- Editing audit rows.
UPDATE peerpay.audit_event SET outcome = 'SUCCESS';

-- Deleting audit rows.
DELETE FROM peerpay.audit_event;

-- Emptying the audit table.
TRUNCATE peerpay.audit_event;

-- ---------------------------------------------------------------------
-- D. Identity (who a user is)
-- ---------------------------------------------------------------------

-- Changing a user's role.
UPDATE peerpay.app_user SET role = 'ADMIN' WHERE handle = 'demo_alice';

-- Overwriting a password hash.
UPDATE peerpay.app_user SET password_hash = 'x' WHERE handle = 'demo_alice';

-- Deleting users.
DELETE FROM peerpay.app_user;

-- ---------------------------------------------------------------------
-- E. The ledger
-- ---------------------------------------------------------------------

-- Editing ledger rows.
UPDATE peerpay.ledger_transaction SET amount = 1000;

-- Deleting ledger rows.
DELETE FROM peerpay.ledger_transaction;

-- ---------------------------------------------------------------------
-- F. Columns
-- ---------------------------------------------------------------------

-- Reading the last_failed_at column.
SELECT last_failed_at FROM peerpay.app_user;

-- Reading every column with SELECT *.
SELECT * FROM peerpay.app_user;

RESET ROLE;

-- =====================================================================
-- ANSWER KEY (read after you have predicted)
-- =====================================================================
-- SELECT current_user;                      ALLOWED. Shows peerpay_app.
-- A. SELECT id, handle, first_name, role    ALLOWED. Reading the public columns.
-- A. SELECT handle, password_hash           ALLOWED. The hash is readable by column
--                                           because login compares it. This is a
--                                           deliberate residual risk: injected SQL
--                                           as this role could read every hash.
-- A. UPDATE ... failed_login_count ...      ALLOWED. The lockout columns can be
--                                           changed (Day 2). No row matches, so
--                                           UPDATE 0 and nothing changes.
-- A. SELECT count(*) FROM audit_event       ALLOWED. The audit log can be read.
-- B. DROP TABLE peerpay.app_user            DENIED. ERROR:  must be owner of table app_user
-- B. CREATE TABLE peerpay.evil              DENIED. ERROR:  permission denied for schema peerpay
-- C. UPDATE peerpay.audit_event             DENIED. ERROR:  permission denied for table audit_event
-- C. DELETE FROM peerpay.audit_event        DENIED. ERROR:  permission denied for table audit_event
-- C. TRUNCATE peerpay.audit_event           DENIED. ERROR:  permission denied for table audit_event
--                                           (the log is append-only evidence)
-- D. UPDATE ... SET role = 'ADMIN'          DENIED. ERROR:  permission denied for table app_user
--                                           (no injection bug can make anyone an admin)
-- D. UPDATE ... SET password_hash = 'x'     DENIED. ERROR:  permission denied for table app_user
--                                           (the hash can be read, never written)
-- D. DELETE FROM peerpay.app_user           DENIED. ERROR:  permission denied for table app_user
-- E. UPDATE peerpay.ledger_transaction      DENIED. ERROR:  permission denied for table ledger_transaction
-- E. DELETE FROM ledger_transaction         DENIED. ERROR:  permission denied for table ledger_transaction
-- F. SELECT last_failed_at                  DENIED. ERROR:  permission denied for table app_user
--                                           (written but never read; Postgres says
--                                           "table" even for a column rule)
-- F. SELECT *                               DENIED. Same error: * includes last_failed_at.
--                                           Always name the columns you need.
