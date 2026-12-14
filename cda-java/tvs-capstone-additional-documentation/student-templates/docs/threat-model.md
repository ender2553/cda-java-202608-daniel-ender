# Threat Model: HarborFT Transaction Validation Service (TVS)

<!--
  TEMPLATE: apprentice deliverable (Lesson 1; part of deliverable type 2).
  This version REPLACES the starter's docs/threat-model.md. It keeps the starter's
  sections and adds threat IDs plus the columns Lesson 1 grades: attack, asset at risk,
  surface threatened and mitigation intent.

  The IDs (VB-n, INJ-n, DI-n) are used again in architecture.md (traceability) and
  test-plan.md (security tests), so keep them stable once assigned.

  Scope this to TVS, not to payments in general. A generic OWASP list is not a threat model.
  Remove these HTML comments as you fill each section in.
-->

## Scope and assets

<!-- What TVS protects: the decision, the transaction data, the immutable audit record,
     service availability. -->

**Trust boundaries:**
1. Browser / merchant system ↔ REST API
2. REST API ↔ data layer
3. TVS ↔ downstream settlement

## Methodology

<!-- How you found the threats. Suggested: walk one transaction from arrival to stored
     decision and ask at each step: what if this step is skipped (bypass)? What if the
     input is hostile (injection)? What if two of these happen at once (integrity)? -->

## 1. Validation-bypass threats

<!-- Ways a transaction reaches ACCEPTED without really passing the rules. Consider:
     first-pass short-circuit, default-allow on an unknown value, type confusion
     ("50" as a string, negative amounts), a rule disabled in the Console being treated
     as "passed". -->

| ID | Attack (concrete) | Asset at risk | Surface threatened (rule / endpoint / class) | Mitigation intent |
|----|-------------------|---------------|----------------------------------------------|-------------------|
| VB-1 | | | | |
| VB-2 | | | | |

## 2. Injection threats

<!-- Untrusted fields interpreted as query or command structure: SQL/JPQL through
     reference, accountId or merchantId; log injection; unsafe deserialization; XSS through
     echoed fields in the Console. -->

| ID | Attack (concrete) | Asset at risk | Surface threatened | Mitigation intent |
|----|-------------------|---------------|--------------------|-------------------|
| INJ-1 | | | | |
| INJ-2 | | | | |

## 3. Data-integrity threats

<!-- Stored decisions corrupted, replayed, reordered or tampered with: duplicate race,
     mutable audit row, replay after an account status change, partial write. -->

| ID | Attack (concrete) | Asset at risk | Surface threatened | Mitigation intent |
|----|-------------------|---------------|--------------------|-------------------|
| DI-1 | | | | |
| DI-2 | | | | |

## Rule-ordering risk

<!-- Copy the ordering / disabled-rule decision from requirements.md Section 4 and say
     which threat ID covers it. -->

## Residual risk and assumptions

<!-- What is out of scope or consciously accepted, and why (e.g. authentication is
     handled upstream; in-memory database in this build). A risk you name but neither
     mitigate nor accept makes the threat model incomplete. -->

| Risk | Accepted or out of scope? | Reason |
|------|---------------------------|--------|
| | | |

## Self-review

- [ ] At least one concrete threat in each of the three classes.
- [ ] No blank mitigation intent.
- [ ] Every validation rule in requirements.md is considered by at least one threat.
- [ ] Every threat ID appears in the traceability table in architecture.md (Lesson 2).
