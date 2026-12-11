# TVS Capstone Team Presentation: Assignment Overview

**Follows:** Phase 8 Capstone, HarborFT Transaction Validation Service (TVS)
**Format:** Three team presentations that, together, tell the full story of one software delivery
**Audience:** Your cohort, your instructor, and invited guests (assume some are not developers)

---

## 1. Why we're doing this

You each built the TVS on your own. On the job, though, nobody ships software alone, and nobody gets to skip explaining it. In this assignment you'll work as a team to explain one stage of the delivery to a mixed audience.

Each team owns one stage of the software development lifecycle (SDLC):

| Team | Stage | The question your team answers |
|------|-------|--------------------------------|
| **Team 1** | Analysis, Design & Preparation | *What did we have to understand and decide before writing code, and why?* |
| **Team 2** | Implementation | *How does the system actually work, and how does the code enforce the design?* |
| **Team 3** | Verification & Testing | *How do we know it works, how do we know it's secure, and what stops a bad build from shipping?* |

Together, the three presentations should sound like **one project told in three chapters**, not three separate talks. Section 5 explains how the teams link up.

---

## 2. What every team delivers

| # | Deliverable | Notes |
|---|-------------|-------|
| 1 | **Slide deck** | Any tool. Aim for **10–12 slides**: your live element and transitions take time too. The outlines in the team guides are menus; merge or cut slides to fit. Put the final file in your team's shared folder before you present. |
| 2 | **A live element** | A demo, a walkthrough of real code or real output (test run, CI run, threat model table). Each team guide suggests one. |
| 3 | **Team Planning Worksheet** | [`04-TEAM-PLANNING-WORKSHEET.md`](04-TEAM-PLANNING-WORKSHEET.md). Hand it in at the end of the planning session. |
| 4 | **Handoff slide** | Your last content slide hands off to the next team (Section 5). |

**Everyone speaks.** Every team member presents at least one section. Planning who says what is part of the job.

---

## 3. Timing

> The times below are defaults. Your instructor will confirm the final schedule.

| Segment | Time |
|---------|------|
| Team 1 presentation | 15 min |
| Team 1 Q&A | 5 min |
| Team 2 presentation (including live demo) | 15 min |
| Team 2 Q&A | 5 min |
| Team 3 presentation | 15 min |
| Team 3 Q&A | 5 min |
| Whole-group wrap-up | 10 min |

Practice to the clock. Running more than 2 minutes over costs points under *Team coordination*, and you'll be stopped at 17 minutes, so put the most important material first.

---

## 4. Whose capstone do you present?

Everyone on your team built their own TVS. Use that to your advantage:

1. **Pick one showcase repo** for any live demo or code walkthrough. Choose the one whose gates are green and whose owner is comfortable driving it live. Write the choice on your worksheet.
2. **Bring in the others' work** with at least one **"How we differed"** slide. Show where team members made different choices: a rule implemented two ways, different test strategies, a different threat ranked as the top risk. Say which approach you'd pick on a real team, and why.

Comparing approaches is often the most interesting part of the talk. It shows you understand the trade-offs, not just your own code.

---

## 5. How the three presentations connect

Each team ends with a handoff slide that sets up the next team. Agree on these with the other teams before presentation day (a 5-minute check-in between team leads is enough).

```
Team 1  ──"Here's what we decided and why"──►  Team 2
Team 2  ──"Here's what we built. Now prove it."──►  Team 3
Team 3  ──"Here's the evidence. Here's what's still a risk."──►  Wrap-up
```

In words: Team 1 hands Team 2 the design decisions. Team 2 hands Team 3 claims about the build. Team 3 hands the wrap-up the evidence and the remaining risks.

| Handoff | What the slide should name |
|---------|----------------------------|
| Team 1 → Team 2 | 2–3 design decisions Team 2 will show in code (for example *fail-closed rules*, *insert-only audit record*, *server is the authority*). |
| Team 2 → Team 3 | 2–3 claims about the build that Team 3 will verify (for example *disabling a rule never turns off the boundary input checks on the request*, *audit records can't be edited through the application*). |
| Team 3 → Wrap-up | Residual risks and what you would do next with more time. |

**Avoid repeating each other.** The overlaps that cause the most trouble are listed below, with the team that owns each one:

| Topic | Owned by | The other teams can… |
|-------|----------|----------------------|
| Threat model (risks + intended mitigations) | Team 1 | Team 3 shows the tests that prove the mitigations |
| Architecture diagram | Team 1 | Team 2 reuses the same diagram to zoom into code |
| The rule engine and the six rules | Team 2 | Team 1 explains *why* rules fail closed; Team 3 shows the tests |
| The immutable audit record | Team 2 (how it's built) | Team 1 (why it's needed), Team 3 (proof it can't be changed) |
| CI/CD pipeline and gates | Team 3 | Team 1 may mention it as a planned constraint |
| AI collaboration log | Team 3 | Any team may quote one entry that fits its stage |
| CORS and ports (8080 / 5173) | Team 2 (the configuration in `WebConfig`) | Team 1 covers them only as environment pitfalls |
| Fail closed | Team 1 (why), Team 2 (the lines of code) | Team 3 shows the tests that prove rejection |

---

## 6. Quick reference: rules, IDs and reason codes

These get mixed up. The **class** is the Java file, the **ID** is what the Rules panel and `PUT /api/rules/{id}` use, and the **reason code** is what a rejection returns.

| Order | Class | Rule ID | Reason code |
|-------|-------|---------|-------------|
| 10 | `AmountBoundsRule` | `AMOUNT_BOUNDS` | `AMOUNT_OVER_LIMIT` |
| 20 | `CurrencyAllowListRule` | `CURRENCY_ALLOW_LIST` | `CURRENCY_NOT_ALLOWED` |
| 30 | `AccountStatusRule` | `ACCOUNT_STATUS` | `ACCOUNT_ON_HOLD` |
| 40 | `DuplicateVelocityRule` | `DUPLICATE_VELOCITY` | `DUPLICATE_TXN` |
| 50 | `SchemaFormatRule` | `SCHEMA_FORMAT` | `SCHEMA_INVALID` |
| 60 | `FraudThresholdRule` | `FRAUD_THRESHOLD` | `RISK_THRESHOLD` |

## 7. Terms to define for your audience

| Term | Plain meaning |
|------|---------------|
| **Fail closed** | When something is missing or uncertain, reject rather than allow |
| **Trust boundary** | A point where data crosses from something you don't control into something you do |
| **Bean Validation** | Annotations on the request (`@NotBlank`, `@Pattern`…) checked before any rule runs; a failure returns HTTP 400 |
| **JPA** | Java Persistence API: how the backend maps Java objects to database tables |
| **Coverage gate** | A build step that fails if tests exercise less than 80% of the code |
| **SAST** | Static Application Security Testing: scans *your* code for security bugs (SpotBugs + FindSecBugs) |
| **SCA** | Software Composition Analysis: scans *your dependencies* for known vulnerabilities (OWASP Dependency-Check, `npm audit`) |
| **OJL 6.a / 6.b / 6.c** | The On-the-Job-Learning competencies the capstone evidences: secure CI/CD deploy, >80% test coverage, validated AI collaboration |
| **CBR** | Competency-Based Rubric: your supervisor's scoring of those competencies |

## 8. Team guides

Each team has its own guide with the scope, the sources to mine, a suggested slide outline, questions to expect, and a readiness checklist:

- [`01-TEAM-1-ANALYSIS-DESIGN-PREP.md`](01-TEAM-1-ANALYSIS-DESIGN-PREP.md)
- [`02-TEAM-2-IMPLEMENTATION.md`](02-TEAM-2-IMPLEMENTATION.md)
- [`03-TEAM-3-VERIFICATION-TESTING.md`](03-TEAM-3-VERIFICATION-TESTING.md)

Read **your** guide closely. Skim the other two so you know what your neighbors will cover.

---

## 9. How you'll be assessed

The full rubric is in [`05-PRESENTATION-RUBRIC.md`](05-PRESENTATION-RUBRIC.md). In short, your team is scored on:

1. **Technical accuracy:** what you say matches what the code and docs actually do.
2. **Evidence:** you show real artifacts, not just claims.
3. **Reasoning:** you explain *why*, including trade-offs and alternatives.
4. **Clarity for a mixed audience:** a non-developer can follow the main story.
5. **Team coordination:** clean handoffs, no repetition, everyone contributes.
6. **Q&A:** honest, accurate answers, including "we didn't do that, and here's what we'd do."

---

## 10. Suggested preparation timeline

| When | What |
|------|------|
| Day 1 (team formation) | Read your team guide. Fill in the worksheet: roles, showcase repo, slide owners. |
| Day 1, end | Team leads meet for 5 minutes to agree on the handoff slides (Section 5). |
| Day 2 | Build slides. Prepare the live element. Collect evidence (screenshots, links to CI runs). |
| Day 3 | Full timed rehearsal at least once. Swap with another team and ask each other the Q&A questions from your guides. |
| Presentation day | Arrive with the demo already running and a fallback ready (see your guide). |

---

## 11. Tips that apply to every team

- **Show, don't tell.** "Every decision is audited" is a claim. Show a row in the decisions table and the entity with no setters, and it becomes evidence.
- **Name the "why" every time.** For each thing you show, say which risk or requirement it addresses.
- **Plan for a demo failure.** Have screenshots or a link to a green CI run ready. A calm switch to the fallback reflects well on you; a frozen screen doesn't.
- **Keep code on slides short.** Show 5–15 lines, with the important line highlighted. Link to the file for the rest.
- **Use the right words.** *Fail closed*, *trust boundary*, *immutable*, *coverage gate*, *SAST/SCA*. Define each one the first time you use it (Section 7 has plain definitions).
- **Make slides readable from the back row.** Body text 24 pt or larger, code 18 pt or larger, dark text on a light background (or the reverse) with strong contrast.
- **Don't rely on colour alone.** If a screenshot shows green/red status, also say "passed" or "failed" out loud and on the slide. Add alt text to images in the shared deck.
