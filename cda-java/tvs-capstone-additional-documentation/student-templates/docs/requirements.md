# Requirements: HarborFT Transaction Validation Service (TVS)

<!--
  TEMPLATE: apprentice deliverable (Lesson 1; part of deliverable type 2).
  Together with threat-model.md and architecture.md this forms the
  "Architecture + threat-model document".

  Write every rule as an ASSERTION a test could check, never as an adjective.
    Not this: "The amount must be reasonable."
    This:     "amount > 0 and amount <= the account's perTransactionLimit;
               otherwise reject with AMOUNT_OVER_LIMIT."
  Remove these HTML comments as you fill each section in.
-->

## 1. Scope note

<!-- Three short items. Keep the rule set close to the reference six. -->

**Rules I will implement:**
<!-- List the reference rules you're keeping, plus any you add or refine and why. -->

**Required vs. optional fields:**
<!-- Fill in the table in Section 2 and summarize here in one sentence. -->

**Non-goals (one line):**
<!-- Example: "TVS decides accept or reject. It does not settle funds, does not contact
     card networks and does not retry rejected transactions." -->

## 2. The transaction record

| Field | Type | Required? | Format / constraint | Notes |
|-------|------|-----------|---------------------|-------|
| `transactionId` | string | | UUID | |
| `accountId` | string | | max 64 chars | |
| `amount` | decimal | | > 0, max 15 integer + 2 fraction digits | |
| `currency` | string | | 3 upper-case letters (ISO-4217) | |
| `merchantId` | string | | max 64 chars | |
| `paymentMethod` | enum | | `CARD` \| `ACH` \| `WALLET` | |
| `timestamp` | string | | ISO-8601 with offset | |
| `reference` | string | | max 256 chars, free text | Untrusted. Never part of a query. |

<!-- The starter's Transaction.java already enforces most of these with Bean Validation.
     Record any refinement you make and why. -->

## 3. Inputs and outputs

**Request:** `POST /api/validate` with the transaction record above as JSON.

**Response:**

```json
{ "decision": "ACCEPTED | REJECTED", "reasonCode": "<code or null>", "transactionId": "<uuid>" }
```

**Every reason code the service can emit:**

| Reason code | Emitted by rule | Meaning |
|-------------|-----------------|---------|
| `AMOUNT_OVER_LIMIT` | | |
| `CURRENCY_NOT_ALLOWED` | | |
| `ACCOUNT_ON_HOLD` | | |
| `DUPLICATE_TXN` | | |
| `SCHEMA_INVALID` | | |
| `RISK_THRESHOLD` | | |

<!-- What does the API return when Bean Validation rejects the body before any rule runs
     (for example HTTP 400)? State it here, because your threat model and tests depend on it. -->

## 4. Validation rules

<!-- One row per rule. The "Assertion" column is the spine of your tests and threat model. -->

| # | Rule id | Order | Assertion (what must be true to pass) | Reason code on failure | Fail-closed behavior (unknown or missing data) |
|---|---------|-------|---------------------------------------|------------------------|-----------------------------------------------|
| R1 | `AMOUNT_BOUNDS` | 10 | | `AMOUNT_OVER_LIMIT` | |
| R2 | | | | `CURRENCY_NOT_ALLOWED` | |
| R3 | | | | `ACCOUNT_ON_HOLD` | |
| R4 | | | | `DUPLICATE_TXN` | |
| R5 | | | | `SCHEMA_INVALID` | |
| R6 | | | | `RISK_THRESHOLD` | |

**Rule ordering and short-circuit decision:**
<!-- Which rule runs first? Does a failure stop evaluation (first-failure-wins)?
     What happens when a rule is DISABLED in the Validation Console: skipped, or treated
     as passed? Explain why your choice can't be used to bypass validation. Flag this
     for your threat model. -->

## 5. Persistence needs

| What is stored | Why | Must survive a restart? | Can it ever change after it's written? |
|----------------|-----|-------------------------|----------------------------------------|
| Audit decision (transactionId, decision, reasonCode, evaluatedAt) | Compliance proof for Raj Patel | | No: insert-only |
| Rule configuration (enabled/disabled) | | | |
| Account and merchant reference data | | | |
| <!-- add rows, e.g. rule-set version in effect --> | | | |

**Immutability requirement:**
<!-- One or two sentences in your own words: a decision, once written, cannot be silently
     altered or deleted. How will someone six months from now know it hasn't been? -->

## 6. Acceptance criteria

<!-- Format: Given <concrete input>, the service returns <concrete outcome>.
     - Tag each criterion with the rule(s) it exercises.
     - Every rule needs at least one ACCEPT and one REJECT criterion.
     - Rewrite anything aspirational ("should be secure") into something a test can assert. -->

| ID | Given (concrete input) | Then (required outcome) | Rule(s) | Test that proves it (fill in later) |
|----|------------------------|-------------------------|---------|-------------------------------------|
| AC-01 | A $50.00 USD card transaction on an active account with a $5,000 limit; the merchant allows USD | `ACCEPTED`, reasonCode `null`, one audit row written | R1–R6 | |
| AC-02 | Same, but amount $7,500.00 | `REJECTED`, `AMOUNT_OVER_LIMIT` | R1 | |
| AC-03 | | | | |
| AC-04 | | | | |

## 7. Self-review checklist

- [ ] Every rule in Section 4 has at least one accept **and** one reject criterion in Section 6.
- [ ] Every reason code in Section 3 appears in at least one acceptance criterion.
- [ ] No rule is written as an adjective.
- [ ] The rule-ordering and disabled-rule decision is written down and flagged in `threat-model.md`.
- [ ] Non-goals are stated.
- [ ] Could Tess Nguyen start designing the architecture from this document without asking what the service does?
