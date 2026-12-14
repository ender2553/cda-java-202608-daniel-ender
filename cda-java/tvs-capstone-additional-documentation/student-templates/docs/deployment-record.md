# Deployment Record: TVS

<!--
  TEMPLATE: apprentice deliverable (Lesson 9; deliverable type 5; primary OJL 6.a evidence).
  This record ties artifacts → gate outcomes → running deployment.
  A deploy done by hand (console clicks, copying files) does not count, even if the
  pipeline exists. Every link must open to a real pipeline run.
  Remove these HTML comments as you fill it in.
-->

## 1. Release summary

| Item | Value |
|------|-------|
| Release version / tag | |
| Commit SHA | |
| Release timestamp (UTC) | |
| Environment | |
| Deployed by (pipeline run link) | |
| Deploy identity used | |

## 2. Released artifacts

| Service | Artifact (image tag / file) | Digest or SHA-256 | Registry / artifact store |
|---------|-----------------------------|-------------------|---------------------------|
| Backend | | | |
| Frontend | | | |

## 3. Gate outcomes that admitted this release

| Gate | Threshold / severity | Result on this run | Evidence (step or report link) |
|------|----------------------|--------------------|--------------------------------|
| Backend coverage | > 80% | | |
| Frontend coverage | > 80% | | |
| Backend SAST | | | |
| Backend SCA | | | |
| Frontend SCA | | | |

## 4. Gate-block demonstration

| | Blocked run | Clean release run |
|---|-------------|-------------------|
| Run link | | |
| Commit | | |
| What changed | <!-- the bad change you pushed on purpose --> | <!-- the revert --> |
| Gate that failed / passed | | |
| Did the deploy job run? | No (show it as skipped) | Yes |

## 5. Deployed service: verification

| Check | Endpoint / URL | Expected | Observed |
|-------|----------------|----------|----------|
| Backend responds | | | |
| Frontend loads and reaches the backend | | | |
| Known-good transaction validates end to end | | `ACCEPTED` and an audit row written | |
| Known-bad transaction is rejected | | `REJECTED` + correct reason code | |

## 6. Secrets handling during deploy

- [ ] No credential appears in the deploy logs (checked run: <!-- link -->).
- [ ] Secrets came from: <!-- secret store name -->
