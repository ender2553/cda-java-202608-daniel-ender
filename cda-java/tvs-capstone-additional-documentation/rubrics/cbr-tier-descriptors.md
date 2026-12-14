# Competency-Based Rubric (CBR): Tier Descriptors

**Use with:** `competency-based-rubric-transaction-validation-service-capstone.xlsx`.
The spreadsheet's **Tier** column has a dropdown (Beginning / Developing / Proficient /
Advanced) but doesn't say what each tier looks like. This page does.

**Audience:** apprentices (read before Lesson 1) and the OJL supervisor (use at signoff).

**The bar:** the CBR is met when **6.a, 6.b and 6.c are all Proficient or Advanced.**
Beginning or Developing means revise and re-rate (see `signoff-procedure.md`), and the
supervisor must write notes saying what's missing.

**The test for every rating:** can the supervisor rate it from the evidence map, the cited
files and the commit history alone, with no follow-up questions? If they have to ask, it's
not yet Proficient.

**About Advanced:** Proficient already includes everything the lessons require. Advanced is
for work beyond the lessons. Items marked *(stretch)* aren't taught in the course;
instructors should mention them as optional extensions.

---

## 6.a: Use CI/CD pipelines to securely package and deploy backend and frontend services

### Beginning

Any one of these:
- No pipeline file, or it doesn't build both services.
- No package or deploy stage.
- The service was deployed by hand.
- A credential appears in plain text in config or logs.

### Developing

The pipeline builds and tests both services, but at least one of these is true:
- A coverage or security gate is **advisory**: it reports but can't fail the run.
- Package or deploy can run when a gate fails.
- Only one service is packaged.
- The deploy job is a placeholder (`echo`) instead of a real deployment.
- The deployment record lacks run links or artifact digests.
- There's no run showing a gate blocking a bad build.

### Proficient

All of these:
- Backend and frontend are built, tested and packaged as **separate artifacts with recorded digests**.
- Coverage and security gates are **blocking**: package and deploy can't run when either fails.
- Secrets come from a secret store; none appear in config or logs.
- The service was deployed **through the pipeline** to the agreed target and verified running
  (a known-good transaction validated end to end).
- `deployment-record.md` links a **blocked run** (a gate failed, deploy skipped) and the
  **clean release run** (gates passed, deploy ran).

### Advanced

Proficient, plus at least two of these:
- Post-deploy smoke tests run automatically in the pipeline and can fail it.
- The deploy identity's permissions are written down and shown to be the minimum needed
  (e.g. a token scoped to one service; a protection rule on the production environment)
  *(stretch)*.
- Third-party actions are pinned to commit SHAs *(stretch)*.
- An SBOM or a signed image is produced for each artifact *(stretch)*.
- A rollback was tested through the pipeline and recorded.

---

## 6.b: Achieve and maintain high code coverage (> 80%) through unit, regression and security testing

### Beginning

Any one of these:
- No tool-generated coverage report.
- Coverage claimed in prose only.

### Developing

A tool-generated report exists, but at least one of these is true:
- Coverage is 80% or lower on either service.
- One of the three test types (unit, regression, security) is missing or can't be told apart.
- Security tests only assert that an exception was thrown, not a safe outcome.
- The pipeline doesn't enforce the threshold on both services.
- There's no logged run showing the coverage gate failing.
- The number comes mostly from happy-path tests.

### Proficient

All of these:
- A committed, **tool-generated** report shows **more than 80%** on both backend and
  frontend, on two consecutive runs.
- Unit, regression and security tests are all present and **identifiable** (tags, naming
  or folders).
- Every threat ID in the threat model maps to a named automated test, and security tests
  assert **safe outcomes** (rejected, not persisted, nothing leaked).
- The pipeline **fails** when coverage is not above 80% on either service, proven by a
  logged red-then-green run.

### Advanced

Proficient, plus at least two of these:
- Branch coverage is reported and above 80% on both services (not just lines).
- A mutation-testing tool report (e.g. PIT for Java, Stryker for JavaScript) is committed,
  with surviving mutants explained *(stretch)*.
- Property-based or fuzz tests exercise the boundary validation *(stretch)*.
- Coverage is tracked over time (e.g. a trend in the pipeline summary) and never dropped
  below the bar after Lesson 7.

---

## 6.c: Explicitly document AI collaboration during development to pass technical assessments and peer code reviews

### Beginning

Any one of these:
- No AI-collaboration documentation.
- A single general statement ("used AI throughout, reviewed everything").

### Developing

AI use is recorded, but at least one of these is true:
- Validation steps are generic ("reviewed it", "it ran").
- Entries were clearly written at the end, not as the work happened.
- The plan wasn't committed before the build.
- Some AI-generated components in the repo have no entry.
- Claims don't point to a test, commit or review note.

### Proficient

All of these:
- The **plan** was committed before the first build commit and names, for each artifact
  type, a concrete check and a reject condition.
- The **AI-collaboration document** (`ai-collaboration-log.md`, finalized in Lesson 10)
  has a framing section and a per-artifact entry for every AI-touched component across
  backend, data layer, frontend, tests and pipeline. Each entry records:
  - what was asked;
  - what was produced;
  - the independent check, with inputs and expected vs. actual results the apprentice derived;
  - the disposition.
- At least one entry shows AI output **refactored or rejected** with the reason, **or** an
  accepted entry is backed by a documented adversarial probe the apprentice designed.
- Every validation claim resolves to evidence in the repo (test name, commit, review note).
- A reviewer could pick any AI-generated component and find its validation without the
  apprentice present.

### Advanced

Proficient, plus at least two of these:
- The log shows a pattern of AI failure modes caught, and a dated update to the plan made
  in response.
- Code carries provenance notes that link to specific log entries.
- A completed peer review by another apprentice (playing Tess Nguyen) is recorded, with
  findings and how each was resolved.
- The framing section compares where AI helped and where it was unreliable, with evidence
  from the log.

---

## Overall status (spreadsheet cell B10)

- **Complete:** all three competencies are Proficient or Advanced.
- **Not Yet Complete:** anything else. Supervisor notes say what to revise.

> **Program decision:** Lesson 11 closes the capstone on the CBR alone, while the brief
> scores the build rubric separately. If your program also requires every build-rubric
> criterion to Pass before marking Complete, say so here before distributing.
