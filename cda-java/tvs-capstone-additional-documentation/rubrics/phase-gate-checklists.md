# Phase-Gate Checklists (Lessons 1–10)

Every lesson ends with a **phase gate**: you can't move to the next lesson until it's met.
These gates are **formative**. They aren't graded and don't replace the CBR signoff in
Lesson 11. Their job is to catch gaps while they're still cheap to fix.

Some gate items go beyond the capstone build rubric's minimum (for example, the blocked
build in Lesson 9). That's deliberate: the build rubric is the floor, and the gates aim at
CBR Proficient.

**How a gate works**

1. You tick each item yourself and commit your work.
2. The instructor checks every item marked **Gate item: Yes**, using the "Not yet if…" column.
   Items marked *Recommended* are good practice but don't block the gate.
3. **Met:** move on. **Not yet:** the instructor names the gap; you fix it and ask for a
   re-check. Most gaps take less than an hour to close. Don't start the next lesson's
   deliverable on top of an unmet gate.

Use one copy per apprentice. Record the date each gate was met.

---

## Lesson 1: Requirements & threat model

| Done? | Item | Gate item? | Not yet if… |
|-------|------|------------|-------------|
| ☐ | Scope note: rules chosen, required vs. optional fields, one-line non-goals | Yes | Non-goals missing |
| ☐ | Every rule written as a testable assertion with its reason code | Yes | Any rule written as an adjective ("must be valid") |
| ☐ | Every rule has at least one acceptance criterion, tagged to the rule | Yes | A rule has no criterion; a criterion isn't checkable |
| ☐ | At least one concrete threat in each class (VB, INJ, DI), each with attack, asset and mitigation intent | Yes | Validation bypass missing; any mitigation intent blank |
| ☐ | Self-review done: requirements, criteria and threats are consistent | Yes | Reason codes in criteria don't match the requirements |
| ☐ | Each rule has both an accept and a reject criterion | Recommended | n/a |
| ☐ | Rule-ordering / disabled-rule decision recorded and flagged as a threat | Recommended | n/a |

Gate met: ____ / ____

## Lesson 2: Secure architecture & AI-collaboration plan

| Done? | Item | Gate item? | Not yet if… |
|-------|------|------------|-------------|
| ☐ | Every boundary has a security decision with reasoning | Yes | Boxes and arrows with nothing written on the arrows |
| ☐ | Traceability table: every threat ID maps to a named control | Yes | Any empty control cell; "the framework handles it" |
| ☐ | Persistence integrity constraints and least-privilege rights listed | Yes | No access map; broad grant assumed |
| ☐ | Secrets: where each lives and how it's kept out of source | Yes | Not addressed |
| ☐ | AI-collaboration plan committed, with a concrete check and reject condition per artifact type, plus log location and entry format | Yes | "I'll review it" as a check; plan not committed |
| ☐ | Coverage and security-gate targets written, with metric, tool and enforcement point (`quality-gates.md` Part A) | Yes | No metric, tool or enforcement point named |

Gate met: ____ / ____

## Lesson 3: Backend validation core

| Done? | Item | Gate item? | Not yet if… |
|-------|------|------------|-------------|
| ☐ | All six rules implemented and fail closed | Yes | Any rule still returns the starter stub; an unknown value is accepted |
| ☐ | Threat-model logic-layer risks addressed (no path reaches ACCEPTED without passing every enabled rule) | Yes | A disabled rule bypasses boundary checks; first-pass short-circuit |
| ☐ | No sensitive data in errors, logs or responses | Yes | Full request logged; offending value echoed in an error |
| ☐ | AI criteria declared before AI code; per-artifact log entries with dispositions | Yes | A single "used AI throughout" line |
| ☐ | At least one by-hand re-derivation recorded | Yes | Only the AI's own suggested test used as the check |
| ☐ | At least 3 commits with intent-explaining messages | Yes | "wip", "update" |
| ☐ | Handoff note 1 written | Yes | Contract or log pointer missing |

Gate met: ____ / ____

## Lesson 4: Secure data layer

| Done? | Item | Gate item? | Not yet if… |
|-------|------|------------|-------------|
| ☐ | No string-built queries anywhere | Yes | Any concatenated or interpolated JPQL/SQL |
| ☐ | Integrity constraints enforced: insert-only audit record, duplicate transactionId rejected, not-null fields | Yes | An update or delete path exists for audit rows |
| ☐ | A failed or partial write rolls back cleanly (verified) | Yes | Half-written decision possible |
| ☐ | Least-privilege rights derived from the access map, or the limitation recorded as residual risk | Yes | Running as an admin user with no acknowledgment |
| ☐ | No plaintext credentials in committed files | Yes | n/a |
| ☐ | AI criteria declared before AI code; per-artifact log entries with dispositions | Yes | No new log entries for persistence work |
| ☐ | At least one adversarial probe recorded (hostile input + observed result) | Yes | Parameterization checked only by reading the code |
| ☐ | At least 3 intent-explaining commits; handoff note 2 written | Yes | n/a |

Gate met: ____ / ____

## Lesson 5: Front-end integration

| Done? | Item | Gate item? | Not yet if… |
|-------|------|------------|-------------|
| ☐ | Runs end to end: submit → validate → persist → shown in the Console | Yes | Any step fails |
| ☐ | Integration contract reconciled (backend, data and boundary decisions agree) | Yes | Console sends or expects fields the backend doesn't |
| ☐ | Hostile input renders as inert text; no stack traces or internals on screen | Yes | `dangerouslySetInnerHTML`; raw error text shown |
| ☐ | A request that skips the Console is still rejected by the backend (verified) | Yes | Rule enforced only in the browser |
| ☐ | A threat-model adversarial case demonstrated end to end (rejected, no leakage, no bypass) | Yes | Only well-formed input demonstrated |
| ☐ | AI criteria declared before AI code; per-artifact log entries with dispositions and at least one adversarial probe | Yes | No frontend log entries |
| ☐ | At least 3 intent-explaining commits; close-out note written | Yes | n/a |

Gate met: ____ / ____

## Lesson 6: Unit & regression tests

| Done? | Item | Gate item? | Not yet if… |
|-------|------|------------|-------------|
| ☐ | Test inventory covers rules, data layer and integration points | Yes | Rules only |
| ☐ | Unit tests: accept and reject per rule; data layer tested directly | Yes | n/a |
| ☐ | Regression tests for each threat-model case and each build-phase defect | Yes | Threat cases not encoded |
| ☐ | Tool-generated baseline coverage report committed; numbers recorded | Yes | Number stated without a report |
| ☐ | Ranked gap list written | Yes | n/a |
| ☐ | At least 4 intent-explaining commits | Yes | n/a |
| ☐ | Test-type convention chosen (tags, names or folders) | Recommended | n/a |

Gate met: ____ / ____

## Lesson 7: Security testing + coverage > 80%

| Done? | Item | Gate item? | Not yet if… |
|-------|------|------------|-------------|
| ☐ | Every threat ID maps to at least one automated security test | Yes | Unmapped threats |
| ☐ | Security tests assert safe outcomes (rejected, not persisted, nothing leaked) | Yes | Tests only assert an exception was thrown |
| ☐ | Hostile input tested at every entry point | Yes | n/a |
| ☐ | More than 80% on both services, on two consecutive runs, report committed | Yes | Exactly 80.0% or lower; one run only; frontend not measured |
| ☐ | Hold-the-line note written (`quality-gates.md` Part B) | Yes | n/a |
| ☐ | At least 4 intent-explaining commits | Yes | n/a |

Gate met: ____ / ____

## Lesson 8: Build the CI/CD pipeline

| Done? | Item | Gate item? | Not yet if… |
|-------|------|------------|-------------|
| ☐ | Pipeline builds both services from a clean checkout | Yes | Relies on local state |
| ☐ | Coverage gate fails the run when coverage isn't above 80% on BOTH services; red-then-green logged | Yes | Frontend coverage not enforced (check the test command turns coverage on) |
| ☐ | Security gate fails the run at the chosen severity; red-then-green logged | Yes | Scan uses `continue-on-error`, or its result is ignored |
| ☐ | Package runs only after both gates pass; artifacts have digests | Yes | Package can run when a gate fails |
| ☐ | Secrets from a secret store; none in config or logs | Yes | Any plaintext credential |
| ☐ | `pipeline-review.md` complete with run links | Yes | n/a |
| ☐ | At least 4 intent-explaining commits | Yes | n/a |

Gate met: ____ / ____

## Lesson 9: Secure package & deploy

| Done? | Item | Gate item? | Not yet if… |
|-------|------|------------|-------------|
| ☐ | Both artifacts published with recorded digests | Yes | n/a |
| ☐ | Deployed through the pipeline to the agreed target; verified running | Yes | Manual deploy; placeholder `echo` deploy |
| ☐ | Blocked bad build shown (deploy skipped) and clean re-run shown (deploy ran) | Yes | Only a green run |
| ☐ | `deployment-record.md` complete; `pipeline-review.md` updated as-run | Yes | Missing links or digests |
| ☐ | At least 2 intent-explaining commits or tags | Yes | n/a |

Gate met: ____ / ____

## Lesson 10: AI-collaboration documentation

| Done? | Item | Gate item? | Not yet if… |
|-------|------|------------|-------------|
| ☐ | Every AI-touched artifact inventoried (backend, data, frontend, tests, pipeline) | Yes | A component in the repo has no entry |
| ☐ | Each entry: decision + specific independent check + disposition | Yes | Generic "reviewed it" |
| ☐ | Every validation claim resolves to a test, commit or review note | Yes | Unbacked claims |
| ☐ | Framing section added at the top of `ai-collaboration-log.md`, written for an assessor and a peer reviewer | Yes | n/a |
| ☐ | Highest-risk entries demonstrated against committed code | Yes | n/a |

Gate met: ____ / ____
