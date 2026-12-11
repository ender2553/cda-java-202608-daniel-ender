# Team 3 Guide: Verification & Testing

**Your question:** *How do we know it works, how do we know it's secure, and what stops a bad build from shipping?*
**Time:** 15 minutes + 5 minutes Q&A
**You go last.** Team 2 hands you claims about the build. Your job is to show the **evidence** for each one, then close the story with what's still a risk.

---

## 1. Your scope

| In scope | Out of scope (another team owns it) |
|----------|-------------------------------------|
| Test strategy: unit, regression, security, web-layer, frontend component tests | Re-explaining how the rules work (Team 2) |
| Coverage: JaCoCo (backend) and Vitest (frontend), both gated at 80% | Re-presenting the threat model (Team 1); you show the *tests* for it |
| Security scanning: SpotBugs + FindSecBugs (SAST), OWASP Dependency-Check and `npm audit` (SCA) | |
| The gated CI/CD pipeline: `backend` + `frontend` → `package` → `deploy` | |
| Tracing threat-model risks to the tests that prove each mitigation | |
| Validating AI-generated work: the AI collaboration log (OJL 6.c) | |
| The evidence map: where each OJL competency is shown | |
| Residual risks and what you'd test next | |

---

## 2. Sources to mine

| Source | What to pull from it |
|--------|----------------------|
| `backend/src/test/` | Your rule, service and web tests. `AmountBoundsRuleTest` is the provided pattern. |
| `frontend/src/**/*.test.ts(x)` | Client and component tests |
| `backend/pom.xml` | JaCoCo `<minimum>0.80</minimum>` bound to `verify`; the `-Psecurity` profile; `failBuildOnCVSS` = 8 |
| `frontend/vite.config.ts` | The Vitest coverage provider and the 80% threshold |
| `.github/workflows/ci.yml` | Job graph, the gates, `needs:`, the `main`-only deploy guard |
| GitHub **Actions** tab | A green run on `main`, plus (ideally) a red run where a gate blocked deploy |
| `target/site/jacoco/index.html`, `frontend/coverage/index.html` | Coverage reports to screenshot |
| `docs/ai-collaboration-log.md` | Entries where AI output was checked, corrected or rejected |
| `docs/evidence-map.md` | Your claim for 6.a / 6.b / 6.c |
| `docs/threat-model.md` | The risks you'll trace to tests |

---

## 3. Key ideas your audience must leave with

1. **Coverage is a floor, not the goal.** 80% line coverage says code *ran* during tests, not that the tests check the right things. Show a test that asserts something meaningful, for example that an unknown account is **rejected**.
2. **Test the failure paths, especially the security ones.** The most valuable tests prove that the system **rejects** what it should: unknown accounts, replayed IDs, malformed input, injection-shaped strings, and proof that disabling a rule never turns off the Bean Validation checks on the request.
3. **Every threat should have a test.** Trace at least three threat-model risks (one per category: validation bypass, injection, data integrity) to a specific test.
4. **Gates make quality non-negotiable.** A coverage or security failure anywhere means `package` never runs, so `deploy` is unreachable. Quality is enforced by the pipeline, not by people remembering.
5. **AI output is verified like any other untrusted input.** Show one log entry where the AI was wrong and how your validation step caught it.
6. **Be honest about the limits.** Name what isn't tested or isn't protected (for example, a database admin can bypass JPA immutability; the `package`/`deploy` steps are placeholders).

---

## 4. Suggested slide outline

This is a menu of 14 ideas. With a live element, **cut or merge to about 10–11 slides**.

| # | Slide | Speaker notes / what to show |
|---|-------|------------------------------|
| 1 | Title + recap of Team 2's handoff | The claims you're about to verify |
| 2 | Test strategy | The test pyramid for the TVS: rule unit tests → service tests → web-layer tests → frontend component tests |
| 3 | A good test, dissected | One test (about 15 lines): arrange / act / assert, and *what risk it covers* |
| 4 | Threat → test traceability | Table: threat-model risk → mitigation → test name. At least one row per category. |
| 5 | Verifying Team 2's claim #1 | The test that proves it |
| 6 | Verifying Team 2's claim #2 | The test that proves it |
| 7 | Coverage results | JaCoCo + Vitest report screenshots; what's *not* covered and why |
| 8 | Security scans | SAST (scans your code) and SCA (scans your dependencies): what each finds, the thresholds, and any finding you had to fix or justify |
| 9 | The pipeline | Job graph: `backend` + `frontend` → `package` → `deploy` (main only) |
| 10 | **LIVE: the gate in action** | See Section 5 |
| 11 | Validating AI work | One log entry: what the AI produced, how you checked it, what you changed |
| 12 | **How we differed** | Different testing strategies across the team. Which found more real bugs? |
| 13 | Evidence map | Where 6.a, 6.b and 6.c are shown |
| 14 | Residual risks & next steps | What you'd test next with more time. **This closes the whole presentation.** |

---

## 5. Your live element (pick one)

- **Watch a gate fail.** On a scratch branch, make the gate fail reliably: temporarily raise the JaCoCo `<minimum>` in `pom.xml` from `0.80` to `0.99`, or delete a whole test class. (Commenting out one test may not drop you below 80%.) Run `mvn verify` in `backend` and show the coverage check failing the build. Restore it, run again, and show it pass. *Run this beforehand so you know the timing; if it's too slow live, use a screen recording.* To see the same failure in CI, open a pull request from the scratch branch: CI only runs on pushes to `main`/`develop` and on pull requests.
- **CI walkthrough.** Open the Actions tab and walk through a real green run on `main`, then a red run where a failing gate stopped `package` and `deploy`. (Your earliest runs failed by design, because the starter's gates fail until the work is done, so you very likely have one.)
- **Coverage report tour.** Open the JaCoCo HTML report, drill into a rule class, and show which branches are covered and which aren't. Say the status out loud ("this branch was never tested"), don't rely on the colours alone.

**Fallback:** keep screenshots of the green run, the red run and the coverage reports open in a tab.

Commands (these work in PowerShell and Git Bash):

```
cd backend
mvn verify
cd ../frontend
npm test
```

---

## 6. Questions to expect in Q&A

1. You have 80%+ coverage. Does that mean the system is secure?
2. What's in the other 20%, and is any of it risky?
3. Which test caught a real bug during your build? What was the bug?
4. What does SpotBugs/FindSecBugs look for that your unit tests wouldn't catch?
5. How does the pipeline guarantee a failing test can't reach production?
6. How did you validate tests the AI wrote? Can an AI-written test pass while proving nothing?
7. What kind of testing is missing entirely (for example end-to-end, load, penetration testing)?

---

## 7. Readiness checklist

- [ ] Threat → test table covers all three risk categories
- [ ] Each of Team 2's handoff claims has a matching test shown on a slide
- [ ] Coverage screenshots for **both** services
- [ ] Links to a green CI run (and, if possible, a red one) bookmarked
- [ ] At least one honest AI-validation example
- [ ] At least one "How we differed" slide
- [ ] Residual-risk slide ready to close the session
- [ ] Each Q&A question in Section 6 has an owner and a rehearsed answer
- [ ] Full timed rehearsal done: ______ minutes
