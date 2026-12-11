# Team 1 Guide: Analysis, Design & Preparation

**Your question:** *What did we have to understand and decide before writing code, and why?*
**Time:** 15 minutes + 5 minutes Q&A
**You go first.** You set up the story the other two teams will finish.

---

## 1. Your scope

You cover everything that happened **before and around** the code: understanding the business problem, reading the contract, identifying risks, making design decisions, and getting the environment ready.

| In scope | Out of scope (another team owns it) |
|----------|-------------------------------------|
| HarborFT's business problem and why the TVS exists | Walking through rule implementations line by line (Team 2) |
| The fixed API contract and what "fixed" means for the team | Test code and coverage numbers (Team 3) |
| The threat model: assets, trust boundaries, the three risk categories | Proving mitigations work (Team 3) |
| Architecture and the key design decisions | The CI pipeline in detail (Team 3) |
| Planning the work: reading the starter, the build phases, estimating | |
| Environment preparation: JDK/Maven/Node versions, ports, CORS, demo-machine readiness | |

---

## 2. Sources to mine

Everything you need is already in your repos. Start here:

| Source | What to pull from it |
|--------|----------------------|
| `README.md`, "What you are building" | The business story: HarborFT, settlement, approve/reject, audit |
| `backend/.../domain/` (`Transaction`, `ReasonCode`, `PaymentMethod`, `Decision`, `ValidationResponse`) and `frontend/src/types.ts` | The API contract: fields, constraints, the six reason codes |
| `docs/threat-model.md` | Assets, trust boundaries, validation-bypass / injection / data-integrity risks |
| `docs/architecture.md` | Components, request flow, security decision at each boundary |
| `README.md`, "Build phases" | The plan of work and the order you tackled it in |
| TVS *System Requirements for Clone, Run, Test & Live Demo* handout | Tool versions, ports, network/proxy issues, demo-day preparation |
| Your own memory | What confused you at first, what you had to look up, what you'd plan differently |

---

## 3. Key ideas your audience must leave with

1. **The problem:** a payment must not reach settlement unless it passes every check, and HarborFT must later be able to **prove** why each payment was approved or rejected.
2. **The contract is fixed.** Six reason codes, each mapped to exactly one rule: `AMOUNT_OVER_LIMIT`, `CURRENCY_NOT_ALLOWED`, `ACCOUNT_ON_HOLD`, `DUPLICATE_TXN`, `SCHEMA_INVALID`, `RISK_THRESHOLD`. A fixed contract lets the frontend and backend be built separately. Explain why that matters on a real team.
3. **The trust boundaries.** Browser ↔ REST API, REST API ↔ data layer, TVS ↔ downstream settlement. The browser is **not** trusted. The server is the authority.
4. **The design decisions that follow from the risks:**
   - **Fail closed:** when in doubt, reject. An unknown account or an unimplemented rule means *reject*, never *allow*. A rule with no config row stays **enabled**; it's only skipped if an admin explicitly turns it off.
   - **Defense in depth:** input is checked at the boundary (Bean Validation on `Transaction`) **and** again inside the rules.
   - **Insert-only audit record:** a decision, once written, can never be changed.
   - **Server-side data:** limits, allow-lists and account status come from the datastore, never from the request.
   - **Quality gates as a requirement:** 80% coverage and clean security scans were part of the requirements from day one, not added at the end.
5. **Preparation matters.** The *System Requirements* handout lists the traps: the wrong JDK version, a busy port 5173 (Vite quietly moves to 5174 and every API call fails with a CORS error), or a corporate network that blocks SSH. Any of these can sink a demo before any code runs.

---

## 4. Suggested slide outline

This is a menu of 15 ideas. **Cut or merge to 10–12 slides** to fit 15 minutes (for example, combine the three threat-model slides into one table).

| # | Slide | Speaker notes / what to show |
|---|-------|------------------------------|
| 1 | Title + team members | |
| 2 | The business problem | HarborFT, the payment-to-settlement flow, what goes wrong without a TVS |
| 3 | What "done" looked like | Working backend + SPA, green gated pipeline, four docs. Mention the OJL competencies 6.a/6.b/6.c in one line, in plain words (see the overview's terms table). |
| 4 | Reading the contract | A sample `Transaction` JSON, with the field constraints called out (UUID id, 3-letter currency, positive amount) |
| 5 | Six rules, six reason codes | Table: rule → reason code → the business risk it addresses. **Reasons only, no code**: Team 2 shows the code. |
| 6 | Assets & trust boundaries | Diagram with the three boundaries marked. Reuse it from `architecture.md`. |
| 7 | Threat model: validation bypass | 1–2 top risks + intended mitigation |
| 8 | Threat model: injection | 1–2 top risks + intended mitigation |
| 9 | Threat model: data integrity | 1–2 top risks + intended mitigation |
| 10 | Architecture | SPA → REST → rules → persistence. Mention first-failure-wins as a *design choice*; leave the engine code to Team 2. |
| 11 | Key design decisions | Fail closed, defense in depth, insert-only audit, server is the authority |
| 12 | **How we differed** | Where team members ranked risks differently or chose different designs, and which you'd pick |
| 13 | Planning & preparation | Build phases, environment pitfalls you hit (JDK version, ports, proxy), how you solved them |
| 14 | Lessons learned | What you'd do differently in analysis/design next time |
| 15 | **Handoff to Team 2** | The 2–3 design decisions Team 2 will show in code |

---

## 5. Your live element (pick one)

- **Contract walk:** open `Transaction.java` and point at the validation annotations, then show the same shape in `types.ts`. *"One contract, two languages."*
- **Threat model walk:** show your `threat-model.md` table and trace one risk to the place in the design that addresses it.
- **Environment check:** run `java -version`, `mvn -v` and `node -v` live and explain why each version matters (the *System Requirements* handout explains why JDK 17 or 21 is required for the coverage tool).

---

## 6. Questions to expect in Q&A

Prepare a short answer for each. One team member should own each question.

1. Why fail closed? Doesn't that reject legitimate payments?
2. Why is the browser not a trust boundary you can rely on, if the SPA already validates the form?
3. Which threat did you rank highest, and why?
4. Why does the audit record matter to a business that has already approved the payment?
5. What did you leave out of scope, and what assumptions does the design rely on (for example, authentication handled upstream, TLS in transit)?
6. If the API contract weren't fixed, what would you have changed?
7. How did you decide the order to build things in?

---

## 7. Readiness checklist

- [ ] Every slide maps to an item in Section 3 or the outline in Section 4
- [ ] The threat model slides use **your team's** real threat-model content, not generic examples
- [ ] At least one "How we differed" slide
- [ ] Every technical term is defined the first time it's used
- [ ] Handoff slide agreed with Team 2's lead
- [ ] Each Q&A question in Section 6 has an owner and a rehearsed answer
- [ ] Full timed rehearsal done: ______ minutes
