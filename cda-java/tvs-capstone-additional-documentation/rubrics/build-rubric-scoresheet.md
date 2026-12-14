# Capstone Build Rubric: Score Sheet

**Use with:** *Capstone Build: Transaction Validation Service* (PDF). That document asks
"Is the artifact built correctly?" This sheet is the fillable version of its eight criteria.
Score each criterion **Pass** or **Not yet**. There is no partial credit; a "Not yet" names
what is missing.

**Scored separately from the CBR.** Lesson 11 closes the capstone on the CBR (6.a, 6.b, 6.c
Proficient or Advanced). *Program decision to confirm: whether all eight criteria must also
Pass.*

**This is the floor.** Some phase gates ask for more than these criteria (for example, the
blocked-build run in Lesson 9, which this rubric says strengthens but isn't required). The
gates aim at CBR Proficient; this sheet checks the minimum build quality.

**Apprentice:** ____________ **Repository URL:** ____________ **Evaluator:** ____________ **Date:** ________

**Before scoring:** check that every deliverable is in the one repository (`docs/` for the
documents). A submission spread across locations is returned for assembly before evaluation.

---

| # | Criterion | Look here | Pass when… | It's "Not yet" if… | Pass / Not yet | Notes |
|---|-----------|-----------|------------|--------------------|----------------|-------|
| 1 | **Requirements and threat model** | `docs/requirements.md`, `docs/threat-model.md` | Rules are written as testable assertions with reason codes; acceptance criteria are tagged to rules; at least one concrete validation-bypass, one injection and one data-integrity threat, each tied to the surface it threatens, with a mitigation or an accepted-risk reason | Generic OWASP list; rules written as adjectives; a threat class missing; a mitigation blank | | |
| 2 | **Secure architecture** | `docs/architecture.md` | All three tiers shown; every boundary has a recorded security decision with reasoning (chosen, protects against, rejected); the traceability table has no empty control cells; threat model and architecture agree | A boundary drawn but not reasoned about; a threat named in one document and absent from the other | | |
| 3 | **AI-collaboration plan** | `docs/ai-collaboration-plan.md` + its commit date | Committed before the first build commit; names where AI is used and a specific verification step and reject condition per artifact type | "I will review the output" as the verification step; plan written after the build | | |
| 4 | **Service implementation** | Repo + run instructions | Evaluator can run it, submit a transaction, see it validated, decided and persisted, and see the decision in the Console. Every AI-generated component that shipped has documented validation | Code doesn't build; any step of the end-to-end path fails; an AI-generated component has no validation record | | |
| 5 | **Test suite and coverage** | Tests, `docs/test-plan.md`, `docs/coverage/` | Unit, regression and security tests present and passing; a tool-produced report shows > 80% on both services; security tests assert safe outcomes against threat-model cases | 80% or lower (79.9% is Not yet); coverage stated in prose only; security tests only add coverage; happy-path-only suite | | |
| 6 | **CI/CD pipeline** | `.github/workflows/ci.yml`, `docs/pipeline-review.md` | Builds, tests, packages and deploys both services; coverage and security gates are conditions that can fail the run; secrets referenced, never embedded | A gate is advisory; deploy reachable when a gate fails; a plaintext credential anywhere in config | | |
| 7 | **Deployment record** | `docs/deployment-record.md` + linked runs | At least one recorded run where gates passed and the service deployed through the pipeline; artifacts and digests listed; deployed service verified | Deployed by hand; deploy job is a placeholder; run links missing or don't open | | |
| 8 | **AI-collaboration documentation and evidence map** | `docs/ai-collaboration-log.md` (finalized, with framing section), `docs/evidence-map.md` | Log names specific decisions, interaction summaries and the validation actually applied to each shipped AI artifact. Evidence map is one page, one row each for 6.a, 6.b, 6.c, citing specific files (with line numbers or stage names) and 2–3 sentences of reasoning specific to the work | Retrospective generalities; a row that paraphrases the competency; references like "the pipeline" or "the tests" without file names | | |

**Result:** ☐ All eight Pass ☐ Not yet: criteria # ________

**What to revise (required for each Not yet):**

1.
2.

**Evaluator signature / date:** ______________________
