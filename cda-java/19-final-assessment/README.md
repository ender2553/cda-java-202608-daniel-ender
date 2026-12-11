# HarborFT — Transaction Validation Service (TVS) · Capstone Starter

> **RTI Academy — Cyber Developer Associate, Phase 8 Capstone.**
> This is the **student starter**. You fork it and complete it. The skeleton,
> configuration, and quality/security gates are provided; the implementations are
> yours to write.

---

## What you are building

**HarborFT** is a (fictional) B2B payments company. Before any payment is sent to
settlement it must pass through the **Transaction Validation Service (TVS)** — the
system you are completing. The TVS accepts a proposed payment transaction, runs it
through a chain of validation rules (schema/format, business limits, counterparty
allow-listing, duplicate/replay detection, account status, and a risk threshold),
and returns an **approve / reject** decision. **Every** decision is written to an
**immutable audit-decision record** so HarborFT can later prove exactly why a
transaction was approved or rejected.

It is a small two-service system:

| Service     | Reference stack                       | Responsibility                                                       |
|-------------|---------------------------------------|---------------------------------------------------------------------|
| `backend/`  | Java 17 · Spring Boot · Maven         | REST validation API, rule engine, JPA/H2 persistence, audit record  |
| `frontend/` | React · TypeScript · Vite             | Operator SPA to submit transactions and review validation decisions |

The API contract (request/response shapes, reason codes, payment methods) is fixed
and already encoded in the provided domain types (`backend/.../domain/`) and the
frontend `src/types.ts` — do not change it.

---

## What's already done for you (do not rebuild)

- **Project skeleton + build config**: `backend/pom.xml` (with the **JaCoCo 80%
  coverage gate** and a `-Psecurity` SAST/SCA profile), `application.yml`, the package
  structure, all **domain** types, the `ValidationRule` interface + `RuleContext` /
  `RuleResult`, and the JPA entities + repositories (including the immutable
  `AuditDecision`).
- **Frontend config**: `package.json` + lockfile, `vite.config.ts` (with the **80%
  Vitest coverage threshold**), `tsconfig*`, `index.html`, `src/types.ts`, entry point,
  test setup, and styling.
- **A worked example you should imitate**:
  - Backend rule **`AmountBoundsRule`** is fully implemented, plus its full test
    **`AmountBoundsRuleTest`**.
  - Frontend **`src/App.test.tsx`** is a complete, passing test.
- **The CI/CD pipeline** (`.github/workflows/ci.yml`) — your deployment target. It is
  intentionally **expected to fail** on a fresh clone until you finish the work and the
  gates pass.

---

## What you implement (the `// TODO` markers)

**Backend** (`backend/src/main/java/com/harborft/tvs/`)

- The **five remaining rule classes** — `CurrencyAllowListRule`, `AccountStatusRule`,
  `DuplicateVelocityRule`, `SchemaFormatRule`, `FraudThresholdRule`. They compile today
  but **fail closed** (reject everything) until you implement them. Use
  `AmountBoundsRule` as your pattern.
- The **service layer** — `ValidationEngine` (the per-rule evaluation loop),
  `ValidationService` (run engine + write the immutable audit record), `RuleService`
  (list / toggle rules).
- The **web controllers** — `ValidationController`, `RuleController`.
- The **`DataSeeder`** — seed accounts, merchants, and a rule-config row per rule.
- The **tests** — replace the test scaffolds; reach the coverage gate.

**Frontend** (`frontend/src/`)

- The typed **API client** (`api/client.ts`).
- The three **components** — `SubmitTransaction`, `DecisionsTable`, `RulesPanel`
  (`App.tsx` already wires them).
- The **tests** — replace the scaffolds; reach the coverage threshold.

**Docs** (`docs/`) — fill the four provided templates:
`threat-model.md`, `architecture.md`, `ai-collaboration-log.md`, `evidence-map.md`.

---

## Build phases (suggested order)

1. **Validation rules** — implement the five stubbed rules (each fail-closed) and their
   tests, mirroring `AmountBoundsRule` / `AmountBoundsRuleTest`.
2. **Engine + persistence** — finish `ValidationEngine`, `ValidationService` (immutable
   audit write), `RuleService`, and the `DataSeeder`.
3. **API + SPA** — implement the controllers, then the frontend API client and the three
   components so an operator can submit a transaction and see decisions.
4. **Tests to gate** — write enough unit / regression / security tests to clear **>80%
   coverage on both services** (the gates fail until you do — that is by design).
5. **Docs + secure deploy** — complete the four `docs/` deliverables and get the gated
   CI/CD pipeline green so the `deploy` job becomes reachable.

---

## How to run & test each service

### Backend (`backend/`) — requires JDK 17+ (Java 21 is fine)

```bash
cd backend
mvn compile            # compiles the skeleton (works today)
mvn test               # runs the test suite
mvn verify             # runs tests + the 80% JaCoCo coverage gate (FAILS until you add tests)
mvn spring-boot:run    # starts the REST API at http://localhost:8080
mvn -Psecurity verify  # adds SAST (SpotBugs/FindSecBugs) + SCA (OWASP Dependency-Check)
```

The backend uses an in-memory **H2** database — no external datastore needed.

### Frontend (`frontend/`) — requires Node 20

```bash
cd frontend
npm install            # install dependencies
npm run dev            # Vite dev server at http://localhost:5173 (proxies to :8080)
npm run build          # production build (works today; builds the placeholder app)
npm test               # Vitest + the 80% coverage threshold (FAILS until you add tests)
npm run coverage       # explicit coverage run
```

---

## The gates must pass before "deploy"

This capstone is graded in part on a **gated CI/CD pipeline** (`.github/workflows/ci.yml`).
Both services must clear an **80% coverage gate** and **clean security scans** before the
pipeline will package and deploy. The `deploy` job depends on `package`, which depends on
both gated service jobs and only runs on `main` — so **a failing coverage or security gate
anywhere makes deploy unreachable.** Getting these gates green is part of the work
(it evidences OJL **6.a** secure package+deploy of both services and **6.b** >80% coverage
via unit/regression/security tests).

---

## Stack substitution (allowed)

The reference stack is **Java / Spring Boot** (backend) and **React / TypeScript / Vite**
(frontend), and this starter is built on it. **You may substitute an equivalent secure
stack** (a different language/framework on either side) **provided you keep the same
guarantees:**

- the same **API contract** and rule behavior (approve/reject with the documented reason
  codes; an immutable audit record for every decision);
- a **>80% automated coverage gate** on each service that **fails the build** when unmet;
- **security scanning** (SAST/SCA or equivalent) wired into the build;
- a **gated CI/CD pipeline** where failing gates **block deploy**.

If you substitute, document the choice and how each gate is satisfied in
`docs/architecture.md`. The provided skeleton is the path of least resistance — substitute
only if you can carry all the gates.

---

## Deliverables & where they live

- Working backend + frontend (the code you implement).
- Passing, gated CI/CD pipeline (`.github/workflows/ci.yml`).
- The four documents in [`docs/`](./docs): `threat-model.md`, `architecture.md`,
  `ai-collaboration-log.md`, `evidence-map.md` (start from the provided templates).

Your `docs/evidence-map.md` is your claim of *where* each OJL competency is demonstrated;
your supervisor scores the same deliverables against the Competency-Based Rubric (CBR).

---

_RTI Academy · Cyber Developer Associate · Phase 8 · Transaction Validation Service
Capstone · Student Starter._
