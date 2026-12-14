# TVS Capstone: Missing Docs, Templates and Rubrics

These fill the gaps found when the TVS capstone starter
(`aomlaw\cda-mlaw-2026-08\cda-java\19-final-assessment`) was reviewed against its course
content (`apprenti-curriculum\wip\SecureTransactionServiceCapstone`) on 2026-12-11.
Nothing in either source folder was changed. Distribute these separately.

## What's here and who gets it

| File | Audience | Use | Fills the gap from |
|------|----------|-----|--------------------|
| `student-handouts/capstone-scenario-packet.md` | Apprentices | Read before Lesson 1 | L1's "scenario packet" (company brief, technical brief, six deliverable types, schedule) didn't exist |
| `student-templates/docs/requirements.md` | Apprentices | L1 | No template for scope note, functional requirements or acceptance criteria |
| `student-templates/docs/threat-model.md` | Apprentices | L1 | **Replaces** starter version: adds threat IDs, attack / asset / surface / mitigation columns |
| `student-templates/docs/architecture.md` | Apprentices | L2 | **Replaces** starter version: adds traceability table, persistence integrity and least privilege, secrets |
| `student-templates/docs/ai-collaboration-plan.md` | Apprentices | L2 | Only a log existed; the plan is graded separately and must come before the build |
| `student-templates/docs/quality-gates.md` | Apprentices | L2 (Part A), L7 (Part B) | Coverage / security-gate targets and the "hold-the-line" note |
| `student-templates/docs/handoff-notes.md` | Apprentices | L3, L4, L5 | Two handoff notes and the build-phase close-out note |
| `student-templates/docs/test-plan.md` | Apprentices | L6, L7 | Test inventory, regression list, gap list, threat-to-security-test mapping |
| `student-templates/docs/pipeline-review.md` | Apprentices | L8, L9 | Pipeline-review document |
| `student-templates/docs/deployment-record.md` | Apprentices | L9 | Deliverable type 5 had no template |
| `student-templates/docs/coverage/README.md` | Apprentices | L6, L7 | Where committed coverage reports go, and the `.gitignore` fix |
| `rubrics/cbr-tier-descriptors.md` | Both | Before L1; at signoff | CBR spreadsheet has a tier dropdown but no descriptions of each tier |
| `rubrics/build-rubric-scoresheet.md` | Instructor (share with apprentices) | L11 | Build rubric existed only as PDF prose; no rule for combining it with the CBR |
| `rubrics/phase-gate-checklists.md` | Both | End of L1–L10 | Ten "you cannot proceed" gates had no criteria |
| `rubrics/signoff-procedure.md` | Both | L11 | Replaces references to the internal `capstone-design-process.md` and the missing CBR change log |
| `instructor/ig-placeholder-fills.md` | Instructor | Before each lesson | All 11 IGs and 5 module overviews had unfilled `{placeholders}` |

## How apprentices install the templates

Copy everything in `student-templates/docs/` into the `docs/` folder of their fork. When
prompted, overwrite `threat-model.md` and `architecture.md` (the new versions contain all
the original sections). Keep the starter's `ai-collaboration-log.md` and `evidence-map.md`.

Deliverable type 6 is two files: the **plan** (`ai-collaboration-plan.md`, Lesson 2) and the
**AI-collaboration document**, which is `ai-collaboration-log.md` kept during the build and
finalized in Lesson 10 by adding a framing section at the top. No new file is created in
Lesson 10.
