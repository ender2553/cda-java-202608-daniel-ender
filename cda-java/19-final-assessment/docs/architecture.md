# Architecture — HarborFT Transaction Validation Service (TVS)

<!--
  TEMPLATE — apprentice deliverable.
  Document the architecture you built: the components, how a transaction flows through
  the system, the security decision at each boundary, and the immutable audit-decision
  record. Diagrams (ASCII or images) are welcome. Remove these comments as you fill in.
-->

## Overview

<!-- One or two paragraphs: what the system does and the high-level shape (SPA +
     REST backend + data layer). A request-flow sketch for POST /api/validate helps. -->

## Components

### 1. React SPA (`frontend/`)

<!-- Responsibility, key modules (api client, the three panels), and why the client is
     NOT a trust boundary. -->

### 2. Spring Boot REST backend (`backend/`)

<!-- The web -> service -> rules -> persistence layering; the rule engine and
     first-failure-wins evaluation; where the system is "the authority". -->

### 3. JPA / H2 data layer

<!-- Entities (Account, Merchant, RuleConfig, the immutable AuditDecision) and the
     repositories. -->

## Security decisions by boundary

<!-- For each trust boundary, the decision you made and why:
     - browser <-> REST API (boundary input validation, CORS, generic errors)
     - REST API <-> data layer (parameterized queries, server-side authority)
     - TVS <-> downstream settlement (audit record as proof). -->

## The immutable audit-decision record

<!-- How and why the audit record is insert-only / tamper-evident, and what it
     guarantees for HarborFT after the fact. -->

## Quality & security enforcement (cross-cutting)

<!-- How the build enforces quality + security: the coverage gates (backend JaCoCo,
     frontend Vitest), the security scans (SAST/SCA, npm audit), and the gated CI/CD
     pipeline that blocks deploy when a gate fails. -->


# Architecture — HarborFT Transaction Validation Service (TVS)

## Overview

The HarborFT Transaction Validation Service (TVS) is a transaction-validation application consisting of two separately deployable services: a React 18 and TypeScript single-page application (SPA), and a Spring Boot REST backend. The Validation Console provides operators with an interface to submit transactions, inspect previously evaluated decisions, and enable or disable validation rules.

The backend is the authoritative source for transaction decisions and rule configuration. It receives transaction requests, validates their input, retrieves trusted account and merchant configuration, evaluates enabled validation rules, and persists the resulting decision. The frontend displays the backend's response but does not independently determine whether a transaction should be accepted.

### Transaction request flow

```text
Operator
   |
   v
React Validation Console
   |
   | POST /api/validate
   v
Spring Boot REST API
   |
   | Request validation
   v
Validation Service
   |
   | Retrieve trusted account and merchant data
   v
JPA Repositories / H2 Database
   |
   | Account, merchant, and rule configuration
   v
Ordered Validation Rules
   |
   | Evaluate enabled rules
   | Stop on first failure
   v
Validation Decision
   |
   | Persist decision
   v
AuditDecision Repository
   |
   | Return validation response
   v
React Validation Console
   |
   v
Display ACCEPTED or REJECTED result
```

The application also exposes endpoints for retrieving decisions and rules and updating rule configuration.

---

## Components

### 1. React SPA (`frontend/`)

The frontend is an independently deployable React application built with TypeScript and Vite.

Its primary components are:

- **SubmitTransaction.tsx:** Provides the transaction submission form and displays the backend's validation result.
- **DecisionsTable.tsx:** Retrieves and displays previously evaluated transactions, including their decisions, reason codes, and evaluation timestamps.
- **RulesPanel.tsx:** Retrieves the registered validation rules and allows operators to enable or disable them through the backend API.
- **api/client.ts:** Centralizes network communication through typed API functions.
- **types.ts:** Defines the shared transaction, decision, validation-result, and rule data structures.

The frontend communicates with the backend through four API operations:

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/validate` | Submit a transaction for validation |
| GET | `/api/decisions` | Retrieve previous decisions |
| GET | `/api/rules` | Retrieve validation rules |
| PUT | `/api/rules/{id}` | Enable or disable a rule |

The API base URL is configurable through `VITE_API_BASE_URL` and defaults to `http://localhost:8080`.

**Security decision:** The browser is not a trusted enforcement boundary. Client-side validation is used only to improve the operator experience. The backend independently validates requests and makes all authoritative transaction and rule-state decisions.

Server-supplied values are rendered through React JSX as text content. The implementation does not rely on `dangerouslySetInnerHTML`.

### 2. Spring Boot REST backend (`backend/`)

The backend is implemented using Java, Spring Boot 3.3.5, Spring Data JPA, and Maven.

It is responsible for request validation, transaction evaluation, rule configuration, persistence, and decision responses.

The major layers are:

- **Web layer:** REST controllers expose the API endpoints and receive HTTP requests.
- **Service layer:** Coordinates transaction validation, rule configuration, and decision persistence.
- **Rule layer:** Contains the ordered validation rules and their evaluation logic.
- **Persistence layer:** Uses JPA entities and Spring Data repositories to retrieve trusted configuration and store decisions.

The backend is the system's authority. A transaction is not accepted simply because the frontend submits it or because its fields appear valid in the browser.

Validation rules are ordered so that evaluation follows a predictable sequence. Rule configuration determines whether a rule is enabled. A failed validation produces a rejection with a reason code rather than allowing the transaction to bypass the validation process.

The backend also supports rule configuration updates independently of frontend state.

### 3. JPA / H2 data layer

The backend uses JPA entities and repositories to separate trusted server-side configuration from incoming transaction data.

The principal entities include:

- **Account:** Stores account identifiers, per-transaction limits, and account status information.
- **Merchant:** Stores merchant identifiers and permitted currencies.
- **RuleConfig:** Stores validation-rule identifiers, names, and enabled/disabled state.
- **AuditDecision:** Stores the outcome of an evaluated transaction, including its identifier, decision, reason code, and evaluation timestamp.

Spring Data repositories provide access to these records.

Account limits and merchant currency permissions are retrieved from trusted backend data rather than accepted as authoritative values from the transaction request.

The decision repository also supports chronological decision retrieval and queries used by transaction-count and time-window checks.

H2 is used as the database for the current application configuration. This provides a lightweight persistence environment for development and testing.

---

## Security decisions by boundary

### 1. Browser to REST API

The browser is treated as an untrusted client.

Security decisions include:

- The backend validates incoming request data independently of frontend validation.
- The backend determines transaction decisions and rule state.
- The frontend communicates through the centralized typed API client.
- Cross-origin requests are restricted to the configured frontend development origin, `http://localhost:5173`.
- Server responses are displayed as escaped JSX text rather than interpreted as HTML.

These controls prevent the frontend from becoming the authority for security-sensitive decisions.

### 2. REST API to persistence layer

The backend retrieves account, merchant, and rule configuration from trusted persistence rather than trusting corresponding client-supplied information.

Spring Data repository operations and bound query parameters are used for database access. This avoids constructing query statements by concatenating untrusted request values.

The validation rules fail closed when required trusted information is missing. For example, the amount rule rejects a transaction with a missing account or an amount that exceeds the account's stored per-transaction limit.

The backend also persists the decision so that an evaluation has a corresponding record.

### 3. Validation decision and downstream processing

The TVS records the outcome of validation so that HarborFT can inspect the result after evaluation.

The current implementation exposes validation and decision-history operations. A separate downstream settlement integration has not been demonstrated as part of this implementation.

Therefore, an ACCEPTED decision represents successful validation by TVS; it should not be interpreted as proof that funds were settled or that a downstream payment processor completed a transaction.

---

## The immutable audit-decision record

The `AuditDecision` entity records the outcome of transaction evaluation.

Its recorded information includes:

- Audit record identifier.
- Transaction identifier.
- ACCEPTED or REJECTED decision.
- Rejection reason code, when applicable.
- Evaluation timestamp.

The entity is designed as an insert-only record:

- It does not expose ordinary setters for changing an existing decision.
- Its persistent fields are configured with `updatable = false`.
- Repository operations support retrieving historical decisions.

This design reduces the risk of accidental modification through normal application persistence operations and provides a record of the decision made at evaluation time.

The audit record supports operational review, troubleshooting, and examination of previous validation outcomes.

**Integrity limitation:** The current implementation establishes application/JPA-level immutability. It does not independently establish database-level write protection, cryptographic signatures, hash chaining, or protection against a privileged database administrator modifying stored records. Those protections would be necessary before describing the record as cryptographically tamper-evident.

---

## Quality & security enforcement (cross-cutting)

Quality is enforced through automated backend and frontend tests, coverage thresholds, and production builds.

### Backend

The backend uses Maven, JUnit, and JaCoCo.

Verification results:

- 107 automated tests passed.
- Zero test failures.
- Zero test errors.
- JaCoCo coverage check passed.
- Maven completed the build successfully.
- Spring Boot packaged the application as `transaction-validation-service-1.0.0.jar`.

### Frontend

The frontend uses Vitest, React Testing Library, and v8 coverage.

Verification results:

- 36 automated tests passed.
- Statement coverage: 98.86%.
- Branch coverage: 94.68%.
- Function coverage: 95.23%.
- Line coverage: 98.86%.
- The configured 80% coverage threshold was exceeded.
- The Vite production build completed successfully.

### Live integration verification

The frontend and backend were also started together and tested through the Validation Console.

The integration checks demonstrated:

- Successful retrieval of validation rules.
- Successful rule enable/disable updates.
- Successful transaction submission.
- Rejection of invalid transactions with a reason code.
- Acceptance of a valid transaction.
- Persistence and display of evaluated decisions.

### CI/CD and security scanning status

The backend and frontend production builds were verified locally. However, an automated CI/CD deployment pipeline, successful deployment runs, SAST/SCA results, and npm audit results have not been established by the verification evidence currently available.

These should only be documented as completed controls when corresponding workflow files and execution reports are available.

---

## Architecture conclusion

The TVS uses a separate React operator interface and Spring Boot validation backend, with the backend maintaining authority over validation decisions and rule configuration.

The architecture separates user interaction, API handling, validation logic, and persistence. Automated tests, coverage gates, production builds, and live integration checks provide evidence that the implemented application behaves as expected.

The audit-decision design provides a persistent record of validation outcomes, with application-level protections against ordinary updates. Stronger database-level and cryptographic integrity controls, as well as a demonstrated downstream settlement integration and automated deployment pipeline, remain outside the verified implementation.