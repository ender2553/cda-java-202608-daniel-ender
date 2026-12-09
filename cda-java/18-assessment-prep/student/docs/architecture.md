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
