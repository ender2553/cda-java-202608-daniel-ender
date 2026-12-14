# Architecture: HarborFT Transaction Validation Service (TVS)

<!--
  TEMPLATE: apprentice deliverable (Lesson 2; part of deliverable type 2).
  This version REPLACES the starter's docs/architecture.md. It keeps every starter
  section and adds the ones Lesson 2 grades: persistence integrity and least privilege,
  secrets handling, and the threat-to-control traceability table.

  The question to answer on every arrow: "What stops a bad transaction from crossing
  this line?" Three boxes and some arrows is not an architecture. An arrow with a
  security decision written on it is.
  Remove these HTML comments as you fill each section in.
-->

## Overview

<!-- One or two paragraphs: what the system does and its shape (SPA + REST backend + data
     layer). Include a diagram (ASCII, Mermaid or an image) with the trust boundaries
     marked. Sketch the request flow for POST /api/validate. -->

## Components

### 1. React SPA (`frontend/`)

<!-- Responsibility, key modules (API client, the three panels), and why the client is
     NOT a trust boundary. -->

### 2. Spring Boot REST backend (`backend/`)

<!-- The web -> service -> rules -> persistence layering; the rule engine and its
     evaluation order; where the backend acts as "the authority". -->

### 3. Data layer

<!-- Entities (Account, Merchant, RuleConfig, the immutable AuditDecision), repositories,
     and the storage engine you chose. -->

## Security decisions by boundary

<!-- One row per boundary. "Rejected alternative" shows you weighed options. -->

| Boundary | Data that crosses it | Security control (what, configured how) | What it protects against (threat id) | Rejected alternative and why |
|----------|---------------------|------------------------------------------|--------------------------------------|------------------------------|
| Browser / merchant system → REST API | Transaction JSON, rule-toggle requests | | | |
| REST API → data layer | | | | |
| Console → rule toggle endpoint | | | | |
| TVS → downstream settlement | | | | |

## Persistence design: integrity and least privilege

**Integrity constraints:**

| Constraint | Where enforced (schema / code / both) | Threat it answers |
|------------|---------------------------------------|-------------------|
| Unique `transactionId` on audit decisions | | Duplicate race (data integrity) |
| Insert-only audit table (no UPDATE / DELETE path) | | Mutable audit record |
| Not-null on decision and evaluatedAt | | Partial write |
| <!-- add rows --> | | |

**Access map → least-privilege rights:**

<!-- List each operation the service performs, then derive the rights from it. Don't
     start from a broad grant and trim. -->

| Operation | Table | Right needed |
|-----------|-------|--------------|
| Write a decision | `audit_decision` | INSERT |
| List decisions for the Console | `audit_decision` | SELECT |
| <!-- ... --> | | |

**Rights the service identity must NOT have:** <!-- e.g. UPDATE/DELETE on audit_decision, DROP, DDL at runtime -->

<!-- If you keep the starter's in-memory H2 database, say how you will demonstrate
     least privilege and schema-level immutability anyway, or record it as an accepted
     residual risk with your reasoning. -->

## Secrets and credentials

<!-- Where each secret lives (CI secret store, environment variable, vault), how it gets
     to the running service, and how you keep it out of source and out of logs.
     List every secret: database password, registry token, deploy credential, NVD API key. -->

| Secret | Stored in | Injected how | Never appears in |
|--------|-----------|--------------|------------------|
| | | | |

## The immutable audit-decision record

<!-- How and why the record is insert-only and tamper-evident, and what that guarantees
     HarborFT after the fact. -->

## Threat-to-control traceability

<!-- Every mitigation intent from threat-model.md gets a row. An empty "Control" cell is a
     finding: add a control, or revise the threat with a written reason. Don't delete
     threats to make the table balance. "The framework handles it" is not a control;
     name the feature, how it's configured and which test proves it. -->

| Threat id | Mitigation intent (from threat model) | Concrete control (component + configuration) | Test that proves it |
|-----------|---------------------------------------|----------------------------------------------|---------------------|
| VB-1 | | | |
| INJ-1 | | | |
| DI-1 | | | |

- [ ] No boundary is left without a security decision.
- [ ] No traceability row has an empty control cell.

## Quality and security enforcement (cross-cutting)

<!-- Summarize how the build enforces quality and security, then point to
     quality-gates.md (targets) and pipeline-review.md (as built). -->

## Stack substitution (only if you changed the stack)

<!-- Name what you substituted and show how each guarantee still holds: same API
     contract, >80% coverage gate that fails the build, SAST/SCA wired in, gated deploy. -->
