# Build-Phase Handoff Notes

<!--
  TEMPLATE: apprentice deliverable (Lessons 3, 4 and 5).
  Write each note at the END of its lesson, before the phase-gate checkpoint.
  Keep each note short. Its job is to pin the contract the next lesson builds against
  and to point at your AI-collaboration log entries.
  Remove these HTML comments as you fill it in.
-->

## 1. Backend-core handoff (Lesson 3)

**Date / commit:** <!-- YYYY-MM-DD, short hash -->

**Rules implemented:**

| Rule id | Order | Reason code | Fail-closed when… | Unit test(s) |
|---------|-------|-------------|-------------------|--------------|
| | | | | |

**Request / response contract the data layer and frontend must honor:**
<!-- Point to requirements.md Section 3 and list any change made since. -->

**By-hand re-derivation (at least one):**

| Input (I chose it) | Expected (I derived it) | Actual | Match? |
|--------------------|-------------------------|--------|--------|
| Amount exactly at the limit | | | |
| One cent over the limit | | | |

**AI-collaboration log entries for this lesson:** <!-- e.g. Entries 1–6 -->

## 2. Data-layer handoff (Lesson 4)

**Date / commit:**

**Persisted data model:** <!-- tables, key columns, constraints; or point to architecture.md -->

**Access contract** (what the frontend and pipeline rely on):

| Operation | Endpoint / method | Table(s) | Right used |
|-----------|-------------------|----------|------------|
| | | | |

**Least-privilege rights granted to the service identity:**

**Adversarial probe (at least one):**

| Hostile input or write (I crafted it) | Expected | Observed |
|---------------------------------------|----------|----------|
| reference = `'); DROP TABLE audit_decision;--` | Stored literally; table intact | |
| Second write with the same transactionId | | |
| Attempt to UPDATE an audit row | | |

**AI-collaboration log entries for this lesson:**

## 3. Build-phase close-out (Lesson 5)

**Date / commit:**

**End-to-end demo:**

| Case | Input | Decision / reason code shown in Console | Audit row written? |
|------|-------|-----------------------------------------|--------------------|
| Valid transaction | | | |
| Threat-model case (e.g. `<img src=x onerror=alert(1)>` in reference) | | Renders as inert text? | |
| Request sent straight to the backend, skipping the Console | | | |

**Integration boundary as built:** <!-- what changed from architecture.md, if anything -->

**Consolidated pointer to AI-collaboration validation entries:**

| Lesson | Area | Log entries |
|--------|------|-------------|
| 3 | Backend core | |
| 4 | Data layer | |
| 5 | Frontend | |
