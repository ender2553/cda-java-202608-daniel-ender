# TVS Capstone: Scenario Packet

**Read this first.** Lesson 1 starts from this packet. It holds the fixed facts the whole
cohort shares: the company, the service, what you hand in, how you're assessed and the
schedule.

---

## 1. Company brief: HarborFT

**Harbor Financial Technologies (HarborFT)** is a fictional B2B payments company of about
400 people, based in Austin, Texas. It provides payment-processing infrastructure for
mid-market merchants. A merchant's checkout system sends a payment to HarborFT, HarborFT
validates it, and approved payments go on to settlement and the card networks.

HarborFT's reputation, and its standing with card networks and bank partners, depends on
three things:

- every transaction is checked correctly;
- every decision can be audited later;
- nothing untrusted reaches the systems that move money.

### People you work with

| Person | Role | What they need from you |
|--------|------|-------------------------|
| **You** | Developer, Payments Platform team; build owner for TVS | n/a |
| **Dana Cole** | Engineering Manager | Approves phase gates; your OJL supervisor at signoff |
| **Raj Patel** | Director of Risk & Compliance | Owns the rule set and the audit requirement; reads the decision records |
| **Tess Nguyen** | Senior Engineer, your peer reviewer | Reviews your AI-assisted code and your AI-collaboration documentation |

---

## 2. Technical brief: the Transaction Validation Service (TVS)

TVS sits in front of HarborFT's settlement pipeline. It:

1. accepts a payment transaction;
2. validates it against a configurable rule set;
3. returns an accept/reject decision with a reason code;
4. stores every decision as an **immutable audit record**;
5. offers a small operator front end, the **Validation Console**, where the Risk team
   inspects decisions and turns rules on or off.

TVS does **not** settle funds, contact card networks or retry rejected transactions.

### Transaction shape

The starter repository fixes the field names (camelCase) and enum values below. The
lessons write the same fields in snake_case (`transaction_id`); they are the same fields.

| Field | Type | Example |
|-------|------|---------|
| `transactionId` | UUID string | `6f1d6e9e-3c4a-4b2a-9f0e-1a2b3c4d5e6f` |
| `accountId` | string | `acct-001` |
| `amount` | decimal | `100.00` |
| `currency` | ISO-4217 code | `USD` |
| `merchantId` | string | `merch-001` |
| `paymentMethod` | `CARD` \| `ACH` \| `WALLET` | `CARD` |
| `timestamp` | ISO-8601 | `2026-01-01T12:00:00Z` |
| `reference` | free-text memo (untrusted) | `invoice 1` |

**Response:** `{ "decision": "ACCEPTED" | "REJECTED", "reasonCode": <code or null>, "transactionId": <uuid> }`

### Reference rule set

| # | Rule | Passes when | Reason code on failure |
|---|------|-------------|------------------------|
| 1 | Amount bounds | amount > 0 and ≤ the account's per-transaction limit | `AMOUNT_OVER_LIMIT` |
| 2 | Currency allow-list | currency is one of the merchant's configured codes | `CURRENCY_NOT_ALLOWED` |
| 3 | Account status | account is active and not on hold | `ACCOUNT_ON_HOLD` |
| 4 | Velocity / duplicate | transactionId not seen before; account under its velocity limit for the window | `DUPLICATE_TXN` |
| 5 | Schema / format | all required fields present, correctly typed, not malformed | `SCHEMA_INVALID` |
| 6 | Fraud-signal threshold | composite risk score below the configured threshold | `RISK_THRESHOLD` |

Every rule **fails closed**: missing or unknown data means reject, never accept.

### API

| Method | Path | Purpose |
|--------|------|---------|
| `POST` | `/api/validate` | Submit a transaction; get a decision |
| `GET` | `/api/decisions` | List audit decisions |
| `GET` | `/api/rules` | List rules and whether each is enabled |
| `PUT` | `/api/rules/{id}` | Enable or disable a rule |

### The Validation Console

Three panels: **Submit transaction**, **Decisions** (the audit trail) and **Rules** (toggles).
The Console never enforces a rule by itself. The backend is always the authority.

### Downstream: the Settlement Pipeline

Only `ACCEPTED` transactions go on to settlement. Settlement is out of scope: you don't
build it. Treat it as the reason a wrongly accepted transaction is expensive.

### What the starter repository gives you

You fork the starter. The project skeleton, domain types, entities, one worked rule
(`AmountBoundsRule`) and its tests, build gates and a CI workflow are provided. You
implement the other rules, the service layer, controllers, frontend and tests, and fill
in the `docs/` templates. See the starter's `README.md`.

---

## 3. The six deliverable types

Everything is submitted in **one repository**. Documents go in `docs/`.

| Type | Deliverable | Where it lives | Lessons |
|------|-------------|----------------|---------|
| 1 | Service code repository (backend, data layer, frontend) | repo root | 3–5 |
| 2 | Architecture + threat-model document | `docs/requirements.md`, `docs/threat-model.md`, `docs/architecture.md` | 1–2 |
| 3 | Automated test suite + coverage report (> 80%) | test folders, `docs/test-plan.md`, `docs/quality-gates.md`, `docs/coverage/` | 6–7 |
| 4 | CI/CD pipeline configuration | `.github/workflows/ci.yml`, `docs/pipeline-review.md` | 8 |
| 5 | Deployment record | `docs/deployment-record.md` | 9 |
| 6 | AI-collaboration documentation | `docs/ai-collaboration-plan.md` (Lesson 2) and `docs/ai-collaboration-log.md` (kept during the build; framing section added in Lesson 10) | 2–10 |

Also committed: `docs/handoff-notes.md` (Lessons 3–5), `docs/evidence-map.md` (Lesson 11) and
the filled-in CBR (Lesson 11).

---

## 4. How you are assessed

Two rubrics, scored separately:

1. **Capstone build rubric:** "Is the artifact built correctly?" Eight criteria, each
   **Pass** or **Not yet**.
2. **Competency-Based Rubric (CBR):** "Did you demonstrate the OJL competencies?" Your
   supervisor rates each competency **Beginning / Developing / Proficient / Advanced**:
   - **6.a**: use CI/CD to securely package and deploy the backend and frontend;
   - **6.b**: reach and hold > 80% coverage through unit, regression and security tests;
   - **6.c**: document AI collaboration with independent validation of AI-generated work.

The capstone is **Complete** when 6.a, 6.b and 6.c are all rated Proficient or Advanced.
*(Whether every build criterion must also Pass is a program rule: confirm with your
instructor.)* Read the tier descriptors (`cbr-tier-descriptors.md`) before you start: they
describe what Proficient looks like.

Each lesson ends with a **phase gate**. You can't move on until it's met (see
`phase-gate-checklists.md`).

---

## 5. Schedule

| Phase | Lesson | Hours | Gate output |
|-------|--------|-------|-------------|
| 1. Scope & secure design | 1. Requirements & threat model | 3 | `requirements.md`, `threat-model.md` |
| | 2. Secure architecture & AI-collaboration plan | 3 | `architecture.md`, `ai-collaboration-plan.md`, `quality-gates.md` Part A |
| 2. Build the service | 3. Backend validation core | 4 | Rules + engine; handoff note 1 |
| | 4. Secure data layer | 4 | Persistence; handoff note 2 |
| | 5. Front-end integration | 4 | Working end to end; close-out note |
| 3. Test to > 80% coverage | 6. Unit & regression tests | 4 | Baseline coverage + gap list |
| | 7. Security testing + coverage | 4 | > 80% on two runs; `quality-gates.md` Part B |
| 4. CI/CD & deploy | 8. Build the CI/CD pipeline | 4 | Both gates proven red-then-green; `pipeline-review.md` |
| | 9. Secure package & deploy | 4 | Deployed through the pipeline; `deployment-record.md` |
| 5. Write-up & signoff | 10. AI-collaboration documentation | 3 | Finalized AI-collaboration log |
| | 11. Evidence map + CBR signoff | 3 | `evidence-map.md`, filled CBR, capstone Complete |
| | **Total** | **40** | |

---

## 6. Glossary

| Term | Meaning |
|------|---------|
| **OJL** | On-the-Job Learning: the competencies your supervisor signs off (6.a, 6.b, 6.c). |
| **CBR** | Competency-Based Rubric: the tiered rubric your supervisor fills in at signoff. |
| **Fail closed** | When data is missing or unexpected, reject. Never default to accept. |
| **SAST** | Static Application Security Testing: scans your source code for insecure patterns (here SpotBugs + FindSecBugs). |
| **SCA** | Software Composition Analysis: checks your dependencies for known vulnerabilities (here OWASP Dependency-Check and `npm audit`). |
| **Gate** | A pipeline step that fails the run (and stops packaging and deploy) when a check fails. A step that only reports is *advisory*, not a gate. |
| **Red-then-green** | Proof a gate works: break something on purpose so the run fails (red), then fix it so the run passes (green), and keep both run links. |
| **Digest** | A SHA-256 fingerprint of a build artifact or image. If one byte changes, the digest changes, so it proves exactly what was deployed. |
| **Least privilege** | Give the service (or deploy identity) only the permissions its operations need, nothing more. |
