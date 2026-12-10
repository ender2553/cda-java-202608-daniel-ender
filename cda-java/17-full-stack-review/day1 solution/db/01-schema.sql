SET ROLE peerpay_owner;
-- =====================================================================
-- 01-schema.sql                  PeerPay (the same file in every snapshot)
-- Run as:       postgres, acting as peerpay_owner (line 1 does that)
-- Connected to: the peerpay_demo database. Run the whole file with F5.
-- Purpose:      the COMPLETE schema for all three days: schema "peerpay",
--               6 tables, every constraint, every index.
--               Day 1 code uses app_user, account, audit_event.
--               Day 2 starts using the lockout columns on app_user.
--               Day 3 uses money_request, ledger_transaction, idempotency_key.
--
-- Idea to teach: the database is the LAST line of defence. Even if the
-- Java validation has a bug (or is bypassed), these constraints refuse
-- bad data. Every constraint below says which rule or threat it enforces.
--
-- Primary keys are BIGINT GENERATED ALWAYS AS IDENTITY: the database
-- hands out ids, a client can never choose one (FR-05).
--
-- All or nothing: pgAdmin runs the file as one request, so if any statement
-- fails nothing is created (and the SET ROLE above is undone).
-- To start over: delete the database, create it again, run 00 to 03.
-- =====================================================================

CREATE SCHEMA peerpay AUTHORIZATION peerpay_owner;
SET search_path TO peerpay;

-- ---------------------------------------------------------------------
-- app_user: one row per person who can sign in.
-- Note: the table is named app_user because USER is a reserved word.
-- ---------------------------------------------------------------------
CREATE TABLE app_user (
  id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

  -- FR-05: 3 to 20 letters, digits or underscore. Blocks markup,
  -- spaces and SQL meta characters from ever reaching a handle.
  handle        varchar(20)  NOT NULL
                CONSTRAINT ck_user_handle_format CHECK (handle ~ '^[A-Za-z0-9_]{3,20}$'),

  -- FR-05: names are required (at least one character). The exact
  -- letter rules (so "<img onerror=...>" is refused) live in the app's
  -- Bean Validation; the DB enforces non-empty and a length cap.
  first_name    varchar(50)  NOT NULL
                CONSTRAINT ck_user_first_name_nonempty CHECK (char_length(first_name) >= 1),
  last_name     varchar(50)  NOT NULL
                CONSTRAINT ck_user_last_name_nonempty  CHECK (char_length(last_name)  >= 1),

  -- FR-05: simple shape check (one @, no spaces). 254 is the practical
  -- maximum length of an email address.
  email         varchar(254) NOT NULL
                CONSTRAINT ck_user_email_shape CHECK (email ~ '^[^@[:space:]]+@[^@[:space:]]+$'),

  -- FR-06 (threats: credential theft, plain-text passwords, weak hashes):
  -- only a BCrypt hash with cost 10 can be stored ($2a$/$2b$/$2y$, then 10,
  -- then 53 characters). A plain-text password does not match this pattern,
  -- and neither does a cheap cost-4 hash, so both INSERTs are refused.
  password_hash varchar(72)  NOT NULL
                CONSTRAINT ck_user_password_hash_bcrypt
                CHECK (password_hash ~ '^\$2[aby]\$10\$[./A-Za-z0-9]{53}$'),

  -- FR-07 (threat: privilege escalation / mass assignment): only two
  -- legal roles. The default is USER, so forgetting the column is safe.
  role          varchar(5)   NOT NULL DEFAULT 'USER'
                CONSTRAINT ck_user_role_valid CHECK (role IN ('USER','ADMIN')),

  frozen        boolean      NOT NULL DEFAULT false,

  -- NFR-11: timestamptz, shown in the browser's local time zone.
  created_at    timestamptz  NOT NULL DEFAULT now(),

  -- Login lockout state (FR-13, threat: password guessing). Created now,
  -- first used on Day 2. The app changes the three columns in ONE atomic
  -- UPDATE. failed_login_count is reset to 0 at the moment the lock is set,
  -- so the CHECK can never see 5: the 5th failure locks instead.
  failed_login_count smallint    NOT NULL DEFAULT 0
                     CONSTRAINT ck_user_failed_login_range CHECK (failed_login_count BETWEEN 0 AND 4),
  locked_until       timestamptz,   -- login is refused while this is in the future
  last_failed_at     timestamptz,

  -- FR-27 (admins never hold money, so they are never frozen): a frozen
  -- ADMIN is impossible. Used from Day 3.
  CONSTRAINT ck_admin_not_frozen CHECK (NOT (frozen AND role = 'ADMIN'))
);

-- FR-05 (threat: duplicate / look-alike identities): handle and email are
-- unique ignoring case, so "Alice" and "alice" cannot both register.
-- This is also what makes registration race-safe: two simultaneous
-- sign-ups cannot both win, the database lets only one through.
CREATE UNIQUE INDEX ux_user_handle_lower ON app_user (lower(handle));
CREATE UNIQUE INDEX ux_user_email_lower  ON app_user (lower(email));

-- Performance only (Day 2 search): makes  LIKE 'abc%'  fast.
CREATE INDEX ix_user_handle_prefix ON app_user (lower(handle) text_pattern_ops);

-- ---------------------------------------------------------------------
-- account: one money account per USER (created with the user, in the
-- same transaction).
-- ---------------------------------------------------------------------
CREATE TABLE account (
  id      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

  -- FR-01: foreign key (no account without a user) and UNIQUE (at most
  -- one account per user).
  user_id bigint        NOT NULL UNIQUE REFERENCES app_user(id),

  -- FR-01 / NFR-10 (threat: overdraft, rounding bugs): exact decimal money,
  -- never float. The CHECK makes a negative balance impossible even if
  -- the application logic is wrong. It is the last line of defence
  -- against double-spending.
  balance numeric(12,2) NOT NULL DEFAULT 0.00
          CONSTRAINT ck_account_balance_nonneg CHECK (balance >= 0)
);

-- ---------------------------------------------------------------------
-- audit_event: the append-only security log (FR-28, NFR-12).
-- The app role gets INSERT and SELECT only (see 02-grants.sql), so
-- nobody can rewrite history through the app.
--
-- Deliberately NO foreign keys: the log is evidence. It must outlive,
-- and not depend on, other rows (and inserting a log line must never
-- take locks on business rows).
-- ---------------------------------------------------------------------
CREATE TABLE audit_event (
  id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  occurred_at    timestamptz NOT NULL DEFAULT now(),
  actor_user_id  bigint,        -- null when the actor is unknown
  actor_handle   varchar(20),   -- a handle never changes, so copying it is safe
  -- NFR-12: a fixed vocabulary of actions. All 12 are listed now so later
  -- days need no schema change for auditing.
  action         varchar(20) NOT NULL
                 CONSTRAINT ck_audit_action_valid CHECK (action IN (
                   'REGISTER','LOGIN_SUCCESS','LOGIN_FAILURE','LOCKOUT',
                   'TOPUP','TRANSFER','REQUEST_CREATED','REQUEST_ACCEPTED',
                   'REQUEST_DECLINED','REQUEST_CANCELLED','FREEZE','UNFREEZE')),
  target_type    varchar(20),
  target_id      bigint,
  outcome        varchar(7)  NOT NULL
                 CONSTRAINT ck_audit_outcome_valid CHECK (outcome IN ('SUCCESS','FAILURE')),
  -- NFR-12: a short code only (for example DUPLICATE). Never free text
  -- from the client, never a password or token.
  reason_code    varchar(40),
  correlation_id uuid           -- ties the row to the server log line and X-Correlation-Id header
);

-- Performance only: the admin audit view (Day 3) is newest-first.
CREATE INDEX ix_audit_time   ON audit_event (occurred_at DESC, id DESC);
CREATE INDEX ix_audit_action ON audit_event (action, occurred_at DESC);

-- ---------------------------------------------------------------------
-- Day 3 tables. Created now, first used on Day 3.
-- ---------------------------------------------------------------------

-- money_request: "please pay me" (FR-23 to FR-25).
CREATE TABLE money_request (
  id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  requester_id bigint        NOT NULL REFERENCES app_user(id),
  payer_id     bigint        NOT NULL REFERENCES app_user(id),
  amount       numeric(12,2) NOT NULL
               CONSTRAINT ck_request_amount_range CHECK (amount BETWEEN 0.01 AND 5000.00),
  memo         varchar(280),
  status       varchar(9)    NOT NULL DEFAULT 'PENDING'
               CONSTRAINT ck_request_status_valid CHECK (status IN ('PENDING','ACCEPTED','DECLINED','CANCELLED')),
  created_at   timestamptz   NOT NULL DEFAULT now(),
  updated_at   timestamptz   NOT NULL DEFAULT now(),
  CONSTRAINT ck_request_not_self CHECK (requester_id <> payer_id)
);
CREATE INDEX ix_request_payer     ON money_request (payer_id, created_at DESC);
CREATE INDEX ix_request_requester ON money_request (requester_id, created_at DESC);

-- ledger_transaction: every money movement, written once, never edited.
CREATE TABLE ledger_transaction (
  id                   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  type                 varchar(8)    NOT NULL
                       CONSTRAINT ck_tx_type_valid CHECK (type IN ('TRANSFER','TOPUP')),
  sender_account_id    bigint        REFERENCES account(id),       -- null for TOPUP
  recipient_account_id bigint        NOT NULL REFERENCES account(id),
  source_label         varchar(40),                               -- TOPUP only
  amount               numeric(12,2) NOT NULL
                       CONSTRAINT ck_tx_amount_positive CHECK (amount > 0),
  memo                 varchar(280),
  request_id           bigint        UNIQUE REFERENCES money_request(id),  -- one request, at most one payment
  created_at           timestamptz   NOT NULL DEFAULT now(),
  -- A NULL comparison is not false, so this passes for a TOPUP (no sender).
  CONSTRAINT ck_tx_not_self CHECK (sender_account_id <> recipient_account_id),
  CONSTRAINT ck_tx_shape CHECK (
       (type = 'TRANSFER' AND sender_account_id IS NOT NULL AND source_label IS NULL
                          AND amount BETWEEN 0.01 AND 5000.00)
    OR (type = 'TOPUP'    AND sender_account_id IS NULL AND source_label = 'Demo Bank (simulated)'
                          AND memo IS NULL AND request_id IS NULL
                          AND amount BETWEEN 1.00 AND 1000.00))
);
CREATE INDEX ix_tx_sender    ON ledger_transaction (sender_account_id, created_at DESC, id DESC);
CREATE INDEX ix_tx_recipient ON ledger_transaction (recipient_account_id, created_at DESC, id DESC);
CREATE INDEX ix_tx_topup_24h ON ledger_transaction (recipient_account_id, created_at) WHERE type = 'TOPUP';

-- idempotency_key: "the same button pressed twice is one payment" (FR-22).
CREATE TABLE idempotency_key (
  user_id        bigint      NOT NULL REFERENCES app_user(id),
  idem_key       uuid        NOT NULL,
  operation      varchar(10) NOT NULL
                 CONSTRAINT ck_idem_operation_valid CHECK (operation IN ('TRANSFER','TOPUP','ACCEPT')),
  fingerprint    char(64)    NOT NULL,            -- SHA-256 hex of the normalized request
  transaction_id bigint      REFERENCES ledger_transaction(id),
  created_at     timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (user_id, idem_key)
);

RESET search_path;
RESET ROLE;

-- The grid below is what you should see: 6 tables, owned by peerpay_owner.
SELECT tablename AS table_name, tableowner AS owner
  FROM pg_tables
 WHERE schemaname = 'peerpay'
 ORDER BY tablename;
