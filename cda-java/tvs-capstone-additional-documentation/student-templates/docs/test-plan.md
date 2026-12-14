# Test Plan: Inventory, Gap List and Security-Test Mapping

<!--
  TEMPLATE: apprentice deliverable (Lessons 6 and 7; supports deliverable type 3, OJL 6.b).
  - Section 1 (inventory) and Section 3 (baseline + gap list): Lesson 6.
  - Section 2 (regression), Section 4 (security mapping) and Section 5 (gap close-out): Lessons 6–7.

  The CBR asks for three test types: unit, regression and security. Make them easy to
  tell apart. Pick ONE convention and state it below, e.g.:
    - JUnit 5 @Tag("unit") / @Tag("regression") / @Tag("security"), or
    - test class suffixes: *Test, *RegressionTest, *SecurityTest, or
    - Vitest describe blocks prefixed "unit:", "regression:", "security:".
  Remove these HTML comments as you fill it in.
-->

**Test-type convention I'm using:**

## 1. Test inventory

| Unit under test | Layer | Behavior it must guarantee | Test class / file | Type |
|-----------------|-------|----------------------------|-------------------|------|
| `AmountBoundsRule` | rules | Passes when 0 < amount ≤ limit; rejects otherwise; rejects an unknown account | `AmountBoundsRuleTest` | unit |
| `ValidationEngine` | service | | | |
| `ValidationService` audit write | service / persistence | | | |
| `AuditDecision` immutability | persistence | | | |
| `ValidationController` | web | | | |
| `api/client.ts` | frontend | | | |
| `SubmitTransaction` | frontend | | | |
| <!-- add every rule, repository and integration point --> | | | | |

## 2. Regression tests

| ID | Source (threat id or defect) | What it pins | Test name | Commit that fixed the original issue |
|----|------------------------------|--------------|-----------|--------------------------------------|
| REG-01 | VB-1 | | | n/a (threat) |
| REG-02 | Defect found in Lesson 3 (see log entry N) | | | |

<!-- Every threat-model case needs at least one regression test. Every defect you found
     during the build (check your AI-collaboration log and commit history) needs one too. -->

## 3. Baseline coverage and ranked gap list (Lesson 6)

| | Backend | Frontend |
|---|---------|----------|
| Baseline line coverage | | |
| Baseline branch coverage | | |
| Report location | | |

**Ranked gap list** (highest risk first):

| Rank | File / method / branch not covered | Why it's risky | Planned test |
|------|------------------------------------|----------------|--------------|
| 1 | | | |

## 4. Threat-to-security-test mapping (Lesson 7)

<!-- Each threat-model case maps to one or more AUTOMATED security tests. Each test must
     assert a SAFE OUTCOME (rejected, not persisted, nothing leaked), not just that an
     exception was thrown. -->

| Threat id | Attack | Entry point | Security test | Asserted safe outcome |
|-----------|--------|-------------|---------------|-----------------------|
| VB-1 | Disabled rule treated as "passed" | `PUT /api/rules/{id}` then `POST /api/validate` | | |
| INJ-1 | SQL metacharacters in `reference` | `POST /api/validate` | | Stored literally; no query altered |
| DI-1 | Same transactionId submitted twice | | | Second is `DUPLICATE_TXN`; only one audit row |
| <!-- one row per threat --> | | | | |

**Malformed / hostile input at every entry point:**

| Entry point | Hostile input | Asserted outcome | Test |
|-------------|---------------|------------------|------|
| `POST /api/validate` | amount as string `"50"` | | |
| `POST /api/validate` | missing currency | | |
| `PUT /api/rules/{id}` | unknown id | | |
| Console render | `<script>` in reference | Rendered as text | |

## 5. Gap list close-out (Lesson 7)

| Gap rank | Closed by test | Coverage after |
|----------|----------------|----------------|
| 1 | | |
