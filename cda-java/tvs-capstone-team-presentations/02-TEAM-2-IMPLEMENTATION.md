# Team 2 Guide: Implementation

**Your question:** *How does the system actually work, and how does the code enforce the design?*
**Time:** 15 minutes (including the live demo) + 5 minutes Q&A
**You go second.** Team 1 hands you the design decisions. Your job is to show each one in real code and in the running app.

---

## 1. Your scope

| In scope | Out of scope (another team owns it) |
|----------|-------------------------------------|
| The six validation rules and how they follow the `AmountBoundsRule` pattern | Why the design was chosen (Team 1; refer back to it briefly) |
| `ValidationEngine`: ordered, first-failure-wins, fail-closed evaluation | Test code, coverage numbers, scan results (Team 3) |
| `ValidationService`: running the engine, then writing the audit record | The CI/CD pipeline (Team 3) |
| `RuleService` and enabling/disabling rules | |
| `ValidationController` / `RuleController` and the error handler | |
| `DataSeeder`: the accounts, merchants and rule-config rows | |
| The SPA: API client, `SubmitTransaction`, `DecisionsTable`, `RulesPanel` | |
| **The live demo** | |

---

## 2. Sources to mine

| Source | What to pull from it |
|--------|----------------------|
| `rules/AmountBoundsRule.java` | The provided pattern. Start here to show how every rule is shaped. |
| `rules/*Rule.java` | Your implementations. Pick 2 to show in detail. |
| `service/ValidationEngine.java` | The evaluation loop and `isEnabled()` (defaults to **enabled** when no config row exists) |
| `service/ValidationService.java` | Where the immutable `AuditDecision` is written |
| `persistence/AuditDecision.java` | No setters, `updatable = false` on every column |
| `web/ValidationController.java`, `web/ApiExceptionHandler.java` | `POST /api/validate`, `GET /api/decisions`, generic error responses |
| `web/RuleController.java` | `GET /api/rules`, `PUT /api/rules/{id}` |
| `config/WebConfig.java` + `application.yml` | CORS allows only `http://localhost:5173` by default (property `tvs.cors.allowed-origin`) |
| `frontend/src/api/client.ts` and `components/` | How the SPA calls the API and renders results safely |

---

## 3. Key ideas your audience must leave with

1. **One pattern, six rules.** Each rule implements `ValidationRule` (`id()`, `name()`, `order()`, `evaluate()`) and returns `RuleResult.pass()` or `RuleResult.fail(ReasonCode)`. Rules run in a fixed order:

   | Order | Class | Rule ID (Rules panel) | Reason code |
   |-------|-------|-----------------------|-------------|
   | 10 | `AmountBoundsRule` | `AMOUNT_BOUNDS` | `AMOUNT_OVER_LIMIT` |
   | 20 | `CurrencyAllowListRule` | `CURRENCY_ALLOW_LIST` | `CURRENCY_NOT_ALLOWED` |
   | 30 | `AccountStatusRule` | `ACCOUNT_STATUS` | `ACCOUNT_ON_HOLD` |
   | 40 | `DuplicateVelocityRule` | `DUPLICATE_VELOCITY` | `DUPLICATE_TXN` |
   | 50 | `SchemaFormatRule` | `SCHEMA_FORMAT` | `SCHEMA_INVALID` |
   | 60 | `FraudThresholdRule` | `FRAUD_THRESHOLD` | `RISK_THRESHOLD` |

   Before any rule runs, **Bean Validation** on `Transaction` checks the request's shape (UUID id, 3 upper-case letters for currency, positive amount). A request that fails it gets HTTP 400 and never reaches the rules.

2. **First failure wins.** The engine stops at the first failing enabled rule and returns that reason code. `ACCEPTED` means every enabled rule passed.
3. **Fail closed, in code.** Show at least one concrete line: an unknown account returns `fail(...)`, and a missing rule-config row means the rule stays **enabled**.
4. **The server is the authority.** The engine looks up the account and merchant from the repositories. Nothing the client sends about limits or status is trusted.
5. **Every decision is recorded, permanently.** `ValidationService` writes one `AuditDecision` per call, approve or reject, and the entity can't be changed after it's written.
6. **The SPA is a convenience, not a control.** It helps operators, but every check also runs on the server.

---

## 4. Suggested slide outline

This is a menu of 14 ideas. The demo takes about 4 minutes, so **cut or merge to about 10 slides** around it.

| # | Slide | Speaker notes / what to show |
|---|-------|------------------------------|
| 1 | Title + recap of Team 1's handoff | Repeat the 2–3 decisions you'll prove in code |
| 2 | Request flow | Reuse Team 1's architecture diagram; trace `POST /api/validate` end to end |
| 3 | The rule pattern | `AmountBoundsRule.evaluate()` (about 15 lines), with the fail-closed lines highlighted |
| 4 | Rule deep-dive #1 | Suggested: `DuplicateVelocityRule`. It has two checks: a **duplicate** check (is this transaction ID already in the audit trail?) and a **velocity** check (too many accepted transactions for one account in a short window: by default 5 per 60 seconds, from `tvs.velocity.*` in `application.yml`). |
| 5 | Rule deep-dive #2 | Suggested: `SchemaFormatRule` or `FraudThresholdRule` |
| 6 | The engine loop | Your `evaluate()` implementation + `isEnabled()` defaulting to enabled |
| 7 | Writing the audit record | `ValidationService` + the setter-free `AuditDecision` |
| 8 | The API surface | The four endpoints, CORS restricted to one origin, generic error messages |
| 9 | Seed data | What `DataSeeder` creates, and how you chose data that exercises every rule |
| 10 | The SPA | Client + three components; how the UI shows reason codes |
| 11 | **LIVE DEMO** | See Section 5 |
| 12 | **How we differed** | Two team members' versions of the same rule or loop, side by side. Which is clearer? Safer? |
| 13 | Hard parts & lessons learned | Bugs you hit, what you'd refactor. You may mention *one* AI example from implementation; Team 3 covers AI validation in depth, so agree with them which entry you'll each use. |
| 14 | **Handoff to Team 3** | The 2–3 claims Team 3 will verify |

---

## 5. Live demo script (about 4 minutes)

Rehearse this exact sequence on the machine you'll present from. Use seeded account and merchant IDs from **your** `DataSeeder`.

**Before you plan the steps, know these two traps:**

- **Velocity limit.** Several quick accepted submissions on the same account can trip the velocity check and return `DUPLICATE_TXN` at the wrong step. Use different seeded accounts across the steps, or check how your implementation counts.
- **Bad shapes never reach the rules.** A lowercase currency such as `usd` fails Bean Validation (HTTP 400) before any rule runs. For the "disallowed currency" step, use a valid-looking code that isn't on your allow-list, such as `XYZ`.

| Step | Action | What you say |
|------|--------|--------------|
| 1 | Show the Validation Console at `http://localhost:5173` with the backend already running | "This is the operator console. Everything it does goes through the REST API." |
| 2 | Submit a **valid** transaction | "Every rule passed, so it's accepted." |
| 3 | Submit one over the account limit | "Rejected with `AMOUNT_OVER_LIMIT`. The limit came from the database, not the form." |
| 4 | Submit the **same transaction ID again** | "Replay detected: `DUPLICATE_TXN`." |
| 5 | Submit with a disallowed currency, or with a held account | Show a second reason code |
| 6 | Open the Decisions table | "Every decision, approve or reject, is in the audit record." |
| 7 | In the Rules panel, disable the rule that rejected step 5, then resubmit that transaction **with a new transaction ID** (the old ID would trip `DUPLICATE_TXN`) | "The toggle is real: now it's accepted, and that decision is audited too. Disabling a business rule never switches off the boundary input validation on the request itself." |
| 8 | Re-enable the rule | Leave the system how you found it |

**Fallback:** if anything fails, switch straight to pre-recorded screenshots or a short screen recording of the same steps. Have it open in a browser tab before you start.

**Before you start:** backend on **8080**, and Vite on exactly **5173** (any other port triggers CORS errors). Vite quietly moves to 5174 if 5173 is busy, so start it with a fixed port and let it fail loudly instead:

```
cd frontend
npm run dev -- --port 5173 --strictPort
```

Make the font size large enough for the back row.

---

## 6. Questions to expect in Q&A

1. Why does the order of the rules matter? What would change if `SchemaFormatRule` ran first?
2. What stops someone from editing an audit record directly in the database? (Be honest about what JPA immutability does and doesn't protect against.)
3. If an admin disables every rule, what happens?
4. How does `DuplicateVelocityRule` decide that something is a duplicate? And separately, what's the velocity limit and where is it configured?
5. Why does the error handler return generic messages instead of the exception details?
6. How does the SPA avoid displaying attacker-controlled text unsafely?
7. Which part of the implementation would you most want a code reviewer to look at, and why?

---

## 7. Readiness checklist

- [ ] Showcase repo chosen; demo machine runs backend + frontend from a fresh start
- [ ] Demo script rehearsed at least twice, timed: ______ minutes
- [ ] Fallback screenshots or recording ready and open
- [ ] Code on slides is 15 lines or fewer, with the key line highlighted
- [ ] Each design decision from Team 1's handoff is visible in at least one slide or demo step
- [ ] At least one "How we differed" slide
- [ ] Handoff slide agreed with Team 3's lead
- [ ] Each Q&A question in Section 6 has an owner and a rehearsed answer
