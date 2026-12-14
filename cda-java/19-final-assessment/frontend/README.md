# Validation Console — Frontend (Student Starter)

The **Validation Console** is the operator front-end the HarborFT Risk team uses to
submit and inspect payment-transaction validation decisions and to toggle validation
rules. It is the React SPA half of the Transaction Validation Service capstone and is a
**separate deployable** from the backend.

This is the **student starter**: the build config, shared types, entry point, test
setup, styling, and a worked-example test (`src/App.test.tsx`) are provided. The API
client, the three components, and the rest of the tests are **yours to implement**
(look for `// TODO`).

## Stack

- React 18 + TypeScript
- Vite (dev server + build)
- Vitest + React Testing Library (tests, v8 coverage, **80% threshold gate**)

## API contract (fixed)

The app talks to the TVS backend. The base URL is read from `VITE_API_BASE_URL` and
defaults to `http://localhost:8080`.

| Method | Path                | Purpose                                   |
| ------ | ------------------- | ----------------------------------------- |
| POST   | `/api/validate`     | Submit a transaction, receive a decision  |
| GET    | `/api/decisions`    | List previously evaluated decisions       |
| GET    | `/api/rules`        | List validation rules                     |
| PUT    | `/api/rules/{id}`   | Enable/disable a rule                     |

All network access must be funneled through the typed client in `src/api/client.ts`
(stubbed for you to implement). The request/response shapes live in `src/types.ts` —
do not change them.

## Security posture to preserve

- The **backend is the sole authority** for validation decisions and rule state. Any
  client-side form validation you add is for UX only and is never the only enforcement
  point.
- Render all server-supplied values through JSX as **text content** (React escapes by
  default); never use `dangerouslySetInnerHTML`. See the `// SECURITY:` notes in the
  source.

## What to implement

```
src/
  api/
    client.ts            TODO: typed fetch wrapper + the 4 API functions (ApiError provided)
    client.test.ts       TODO scaffold
  components/
    SubmitTransaction.tsx   TODO: the submit form  (+ .test.tsx scaffold)
    DecisionsTable.tsx      TODO: the decisions table (+ .test.tsx scaffold)
    RulesPanel.tsx          TODO: the rules toggles  (+ .test.tsx scaffold)
  test/setup.ts          RTL/jest-dom setup (provided)
  types.ts               Shared domain types — mirrors the API contract (provided)
  App.tsx                Composes the three panels (provided, already wired)
  App.test.tsx           WORKED EXAMPLE — a complete passing test; imitate its shape
  main.tsx               React entry point (provided)
```

## Getting started

```bash
npm install

npm run dev    # Vite dev server at http://localhost:5173 (point elsewhere with VITE_API_BASE_URL=...)
npm run build  # production build — works today (builds the placeholder app)
npm test       # Vitest + 80% coverage threshold — FAILS until you add tests (by design)
npm run coverage
```

The 80% coverage threshold in `vite.config.ts` is a **gate**: getting it green by writing
real component + client tests is part of the capstone (OJL 6.b).
