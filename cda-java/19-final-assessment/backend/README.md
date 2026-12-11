# Transaction Validation Service (TVS) — Backend (Student Starter)

The HarborFT capstone backend. It validates B2B payment transactions against a rule
set before settlement, persists every decision as an **immutable audit record**, and
exposes a REST API consumed by the React (Vite) front-end in `../frontend`.

This is the **student starter**: the skeleton, domain types, persistence layer, and the
build/coverage/security gates are provided. The rule logic, service/engine wiring,
controllers, seeder, and tests are **yours to implement** (look for `// TODO`).

## Stack

- Spring Boot 3.3.5 (Web + Data JPA + Validation)
- Java 17 source level (builds/runs on Java 21)
- H2 in-memory database (runtime)
- Maven build with a JaCoCo **80% coverage gate** (bound to `verify`)
- JUnit 5 + Mockito + Spring Test
- Optional `-Psecurity` profile: SpotBugs + FindSecBugs (SAST) and OWASP
  Dependency-Check (SCA)

## Package layout

```
com.harborft.tvs
├── TransactionValidationServiceApplication   # Spring Boot entry point (provided)
├── domain        # API contract types: Transaction, ValidationResponse, enums (provided)
├── rules         # ValidationRule + RuleContext/RuleResult (provided);
│                 #   AmountBoundsRule fully implemented (WORKED EXAMPLE);
│                 #   the other 5 rules are stubbed (// TODO, fail-closed)
├── service       # ValidationEngine, ValidationService, RuleService (// TODO bodies)
├── persistence   # JPA entities (incl. immutable AuditDecision) + repositories (provided)
├── web           # REST controllers (// TODO) + DTOs + global exception handler (provided)
└── config        # CORS + Clock beans (provided); DataSeeder (// TODO)
```

## How validation should work

`POST /api/validate` → `ValidationService.validate()`:
1. `ValidationEngine` resolves account + merchant config from the datastore (the backend
   is the authority — client values are only lookup keys).
2. Each **enabled** rule runs in declared order; the **first failure wins** and its
   `ReasonCode` is returned. `ACCEPTED` only if all enabled rules pass.
3. An immutable `AuditDecision` is written for every outcome.

## The 6 rules (each a class behind `ValidationRule`, all fail-closed)

| Order | Rule | Reason code on failure | Status in starter |
|------|------|------------------------|-------------------|
| 10 | `AmountBoundsRule` | `AMOUNT_OVER_LIMIT` | **implemented (worked example)** |
| 20 | `CurrencyAllowListRule` | `CURRENCY_NOT_ALLOWED` | TODO |
| 30 | `AccountStatusRule` | `ACCOUNT_ON_HOLD` | TODO |
| 40 | `DuplicateVelocityRule` | `DUPLICATE_TXN` | TODO |
| 50 | `SchemaFormatRule` | `SCHEMA_INVALID` | TODO |
| 60 | `FraudThresholdRule` | `RISK_THRESHOLD` | TODO |

## API contract (fixed)

Base path `/api`. CORS is enabled for `http://localhost:5173` (Vite dev server).

| Method | Path | Body | Response |
|--------|------|------|----------|
| `POST` | `/api/validate` | `Transaction` | `200` `ValidationResponse` (and persists an audit decision) |
| `GET`  | `/api/decisions` | — | `200` array of `{ id, transactionId, decision, reasonCode, evaluatedAt }` |
| `GET`  | `/api/rules` | — | `200` array of `{ id, name, enabled }` |
| `PUT`  | `/api/rules/{id}` | `{ "enabled": boolean }` | `200` updated rule |

`paymentMethod` ∈ `CARD | ACH | WALLET`.
`reasonCode` ∈ `AMOUNT_OVER_LIMIT | CURRENCY_NOT_ALLOWED | ACCOUNT_ON_HOLD | DUPLICATE_TXN | SCHEMA_INVALID | RISK_THRESHOLD` (or `null` when accepted).

## Security posture to preserve

The skeleton already encodes (and marks with `// SECURITY:` comments) the defenses you
must keep intact as you implement: boundary input validation (`@Valid` + `SchemaFormatRule`),
backend-as-authority, parameterized-only persistence (no string-concatenated SQL), the
immutable audit trail, generic non-revealing errors, fail-closed rules, and restricted CORS.
Your `docs/threat-model.md` should map these to the risks they mitigate.

## Build & run

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)   # or any JDK 17+

mvn compile           # compiles the skeleton today
mvn test              # runs the suite
mvn verify            # tests + 80% coverage gate — FAILS until you add tests (by design)
mvn spring-boot:run   # API at http://localhost:8080/api/...
mvn -Psecurity verify # adds SAST + SCA (OWASP downloads the NVD DB on first run; slow)
```

Quick smoke test (after you implement the rules + seeder):
```bash
curl -s -X POST http://localhost:8080/api/validate \
  -H 'Content-Type: application/json' \
  -d '{"transactionId":"6f1d6e9e-3c4a-4b2a-9f0e-1a2b3c4d5e6f","accountId":"acct-001","amount":100.00,"currency":"USD","merchantId":"merch-001","paymentMethod":"CARD","timestamp":"2026-01-01T12:00:00Z","reference":"invoice 1"}'
```
