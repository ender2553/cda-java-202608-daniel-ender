# Pipeline Review: TVS CI/CD

<!--
  TEMPLATE: apprentice deliverable (Lesson 8; updated in Lesson 9; supports deliverable
  type 4, OJL 6.a / 6.b).
  An evaluator should be able to read this, open the workflow file, and see that a
  failing coverage or security check stops the run. Cite the workflow file and line
  numbers. Remove these HTML comments as you fill it in.
-->

**Workflow file:** `.github/workflows/ci.yml` <!-- or your platform's equivalent -->
**Triggers:** <!-- branches / events -->

## 1. Stages in order

| # | Job / stage | Lines in workflow | What it does | Blocking gate? | Runs only if… |
|---|-------------|-------------------|--------------|----------------|---------------|
| 1 | backend | | Build, test, coverage gate, SAST/SCA | Yes | |
| 2 | frontend | | | | |
| 3 | package | | | | both service jobs pass |
| 4 | deploy | | | | package passes and branch is main |

## 2. Coverage gate

| | Backend | Frontend |
|---|---------|----------|
| Metric and threshold (must fail at exactly 80.0%) | | |
| Command / step that fails the run | | |
| Machine-readable report produced | | |

## 3. Security gate

| Check | Tool | Severity bar | Threat-model justification |
|-------|------|--------------|----------------------------|
| | | | |

## 4. Secrets

| Secret | Source (e.g. GitHub Actions secret / environment secret) | Used by step | Masked in logs? |
|--------|-----------------------------------------------------------|--------------|-----------------|
| | | | |

- [ ] No plaintext credential anywhere in the workflow file or committed config.

## 5. Artifacts

| Artifact | Produced by | Digest / checksum recorded where | Published to |
|----------|-------------|----------------------------------|--------------|
| Backend JAR / image | | | |
| Frontend `dist/` / image | | | |

## 6. Red-then-green proof

| Gate | Red run (link) | What I broke on purpose | Green run (link) |
|------|----------------|-------------------------|------------------|
| Coverage | | e.g. disabled a test class | |
| Security | | e.g. added a dependency with a known high CVE | |

## 7. As-run update (Lesson 9)

<!-- Fill in after your first real deploy. -->

| Item | Value |
|------|-------|
| Deploy target | |
| Deploy identity and its permissions (least privilege) | |
| How secrets reach the deploy step | |
| Changes from Section 1 since Lesson 8 | |
