# Quality Gates: Coverage and Security Targets

<!--
  TEMPLATE: apprentice deliverable.
  - Part A is written in Lesson 2 (targets, before any code).
  - Part B is written in Lesson 7 (the "hold-the-line" note, once coverage is above 80%).
  pipeline-review.md (Lesson 8) shows how the pipeline enforces what you commit to here.
  Remove these HTML comments as you fill it in.
-->

## Part A: Targets (Lesson 2)

### Coverage target

| | Backend | Frontend |
|---|---------|----------|
| Threshold | > 80% | > 80% |
| Metric (line / branch / both) | | |
| Tool | | |
| Command that enforces it | | |
| Where it's enforced (local build, CI stage) | | |
| Threshold value set in the tool | | |

<!-- Branch coverage is stronger for a rule-heavy service. If you choose line only, say why.
     "More than 80%" means exactly 80.0% FAILS. Tool thresholds usually pass at exactly the
     number you set, so set them just above 80 (JaCoCo minimum 0.801, Vitest 80.1). -->

**How the target ties to the acceptance criteria:**
<!-- Which acceptance criteria in requirements.md will the tests exercise? If your criteria
     are thin, the target will be hard to hit honestly. -->

### Security gate

| Check | Tool | What it catches | Severity that fails the build | Why that severity (link to a threat) | Enforcement point (command / CI stage) |
|-------|------|-----------------|-------------------------------|--------------------------------------|----------------------------------------|
| SAST (backend) | | | | | |
| SCA (backend dependencies) | | | | | |
| SCA (frontend dependencies) | | | | | |
| Required injection test(s) | | | Any failure | | |

**What "the gate fails" means in practice:**
<!-- e.g. "The CI run is marked failed, package and deploy don't run, and no artifact is
     published." -->

## Part B: Hold-the-line note (Lesson 7)

| | Backend | Frontend |
|---|---------|----------|
| Measured coverage, run 1 (line / branch) | | |
| Measured coverage, run 2 (line / branch) | | |
| Report location in repo | `docs/coverage/backend/` | `docs/coverage/frontend/` |
| Command | | |
| How CI fails at 80% or below | | |

<!-- Two consecutive full runs must both exceed 80%. Paste the summary line from each run. -->

**How I proved the gate actually blocks:**
<!-- Link the red run (coverage dropped below 80% on purpose) and the green run after the fix.
     The pipeline-review.md document links these too. -->
