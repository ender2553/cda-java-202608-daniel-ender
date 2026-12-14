# AI-Collaboration Plan: HarborFT Transaction Validation Service (TVS)

<!--
  TEMPLATE: apprentice deliverable (Lesson 2; seeds deliverable type 6; evidences OJL 6.c).

  Write this BEFORE you write any code. Its value is that it commits you in advance,
  and Tess Nguyen will hold your build to it.

  For every row, answer: "How will I know this AI output is correct and secure
  WITHOUT trusting the AI?"
    "I'll review it" and "it ran" are NOT verification steps.
    "Review it for WHAT, and what would make me REJECT it?" is.

  Commit this file (with a date) before your first build commit so the timeline is
  visible in git history. Remove these HTML comments as you fill it in.
-->

**Plan date:** <!-- YYYY-MM-DD; commit before your first build commit -->

## 1. Where AI will and will not be used

| Build activity | Will AI be used? | How (generate / draft then edit / review only) | Why |
|----------------|------------------|------------------------------------------------|-----|
| Validation rule logic (the 5 rules you implement; `AmountBoundsRule` is provided) | | | |
| Rule engine loop and service layer | | | |
| Persistence / audit write | | | |
| REST controllers | | | |
| Frontend API client and components | | | |
| Unit and regression tests | | | |
| Security tests | | | |
| CI/CD pipeline configuration | | | |
| Docs (threat model, architecture) | | | |

**Deliberately hand-written (AI may review but not generate):**
<!-- e.g. the fail-closed checks and the disabled-rule handling. Say why. -->

## 2. Independent-validation method per artifact type

<!-- One row per artifact TYPE. Each needs a named criterion and a concrete reject condition.
     Examples of real verification steps:
     - Persistence: read line by line for bound parameters, then send a reference of
       '); DROP TABLE audit_decision;-- and assert the table is intact and the value
       stored literally.
     - Validation logic: trace field by field against requirements.md Section 4; confirm
       an unknown account or missing data REJECTS.
     - Tests: break the code on purpose (flip <= to < on the limit check) and confirm a
       test goes red. A test that stays green is vacuous.
     - Frontend: confirm a <script> reference renders as inert text and that no rule is
       enforced only in the browser. -->

| Artifact type | Criteria it must meet (traceable to requirements / threat model) | Independent check I will perform | I will REJECT or refactor it if… |
|---------------|-------------------------------------------------------------------|----------------------------------|----------------------------------|
| Validation rule logic | | | |
| Persistence code | | | |
| Controllers / boundary handling | | | |
| Frontend rendering and API calls | | | |
| Tests | | | |
| Pipeline configuration | | | |

## 3. What gets recorded, and where

**Running log location:** `docs/ai-collaboration-log.md`

**When I write an entry:** <!-- at the moment of each accept / refactor / reject decision, not at the end -->

**Each entry contains:**

```markdown
### Entry N: <artifact> (<YYYY-MM-DD>)
- Artifact and location: <file / class / test, commit hash>
- What I asked the AI for: <one-line prompt summary>
- What it produced: <summary>
- Criteria applied: <from Section 2 of the plan>
- Independent check: <the input I chose, the expected result I derived myself, the actual result>
- Disposition: accepted / refactored (what changed) / rejected (why)
- Evidence: <test name, commit, or review note someone can open>
```

**Provenance in code:** <!-- e.g. a one-line comment "// AI-drafted, validated: log entry 4" -->

## 4. Review

- [ ] Every row in Section 1 marked "yes" has a matching artifact type in Section 2.
- [ ] Every Section 2 row has a concrete reject condition.
- [ ] The log location and entry format are fixed.
- [ ] This plan is committed before my first build commit.
