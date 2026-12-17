# Threat Model — HarborFT Transaction Validation Service (TVS)

\<!--   TEMPLATE — apprentice deliverable.   Document the security risks YOUR implementation defends against. Organize them into   the three categories the capstone calls out: validation bypass, injection, and data   integrity. For each risk, state the threat, the realistic attack, and your mitigation   intent (and where in the code it lives). A STRIDE-informed lens is fine.   Remove these HTML comments as you fill each section in. -->

This threat model documents the security risks addressed by the current TVS backend implementation. The original instructional comments are retained for reference.

## Scope and assets

\<!-- What is the TVS protecting? Name the assets (the validation decision, the      transaction data, the immutable audit record, the service availability) and the trust      boundaries (browser <-> REST API, REST API <-> data layer, TVS <-> settlement). -->

### Assets

- **Validation decisions:** ACCEPTED or REJECTED outcomes and their reason codes.
- **Transaction data:** Account, merchant, amount, currency, payment method, timestamp, and reference information.
- **Audit records:** Persistent decision records and evaluation timestamps.
- **Rule configuration:** Enabled or disabled status of validation rules.
- **Service availability:** Reliable transaction evaluation and access to decision history.

### Trust boundaries

- **Browser/client ↔ REST API:** Incoming transaction data is untrusted and requires validation.
- **REST API ↔ application services:** Server-side validation and authoritative data resolution must be enforced.
- **Application services ↔ persistence layer:** Database operations must preserve integrity and prevent injection.
- **TVS ↔ settlement system:** TVS supplies validation decisions; settlement enforcement is outside the demonstrated backend implementation.

## Methodology

\<!-- Briefly describe how you enumerated risks (e.g. STRIDE per boundary) and how each
&#x20;    risk maps to a mitigation in your build. -->

Risks were identified using a STRIDE-informed review of the client/API, application/service, and persistence boundaries. The analysis focuses on the three capstone categories: validation bypass, injection, and data integrity.

Each risk includes a realistic threat scenario, mitigation intent, and the relevant implementation location. Controls are documented based on the current backend implementation. Protections that depend on infrastructure or external authorization are identified as assumptions or residual risks.

## 1. Validation-bypass risks

\<!-- Document each way an attacker could get a bad transaction APPROVED (e.g. disabling
&#x20;    a rule, fail-open defaults, missing server-side authority) + your mitigation. -->

### VB-01 — Invalid input accepted

**Threat:** An attacker submits malformed transaction data in an attempt to obtain an approval.

**Attack:** A client submits a missing transaction identifier, invalid currency, nonpositive amount, excessive decimal precision, or missing required field.

**Mitigation:** Reject malformed requests at the API boundary and perform additional server-side schema checks. The backend does not rely on client-side validation.

**Implementation:**

- `Transaction.java` — Bean Validation constraints.
- `ValidationController.java` — `@Valid` request validation.
- `SchemaFormatRule.java` — server-side format and consistency checks.
- `ApiExceptionHandler.java` — generic validation error responses.

### VB-02 — Client-supplied values treated as authoritative

**Threat:** A malicious client attempts to manipulate account limits or merchant currency restrictions.

**Attack:** The client submits favorable account or merchant configuration values instead of relying on trusted server-side records.

**Mitigation:** Account and merchant information is resolved from backend persistence using identifiers supplied by the client. Client values are lookup keys, not authoritative configuration.

**Implementation:**

- `ValidationEngine.java`
- `AccountRepository.java`
- `MerchantRepository.java`
- `AmountBoundsRule.java`
- `CurrencyAllowListRule.java`

### VB-03 — Rule failures cause approval

**Threat:** A rule execution error or missing configuration results in a transaction passing without adequate validation.

**Attack:** A rule throws an exception or returns an invalid result, and the engine treats the transaction as approved.

**Mitigation:** The engine fails closed. Rule execution errors and invalid results result in rejection. Missing rule configuration defaults to enabled rather than silently disabling validation.

**Implementation:**

- `ValidationEngine.java`
- `ValidationRule.java`
- `RuleService.java`

### VB-04 — Unauthorized or accidental rule disablement

**Threat:** Disabling a validation rule weakens transaction screening.

**Attack:** A caller attempts to disable a rule through the rule-management endpoint.

**Mitigation:** Rule management validates that the requested rule is registered. Administrative authorization must be enforced by an authentication/authorization layer or upstream gateway. Role-based access control is not demonstrated in the current backend.

**Implementation:**

- `RuleController.java`
- `RuleService.java`
- `RuleConfigRepository.java`

## 2. Injection risks

\<!-- Document injection vectors (SQL/JPQL, log injection, reflected input in errors) +
&#x20;    how your code neutralizes them (parameterized queries, no string-concatenated SQL,
&#x20;    generic error messages, output escaping in the SPA). -->

### IN-01 — SQL or JPQL injection

**Threat:** Attacker-controlled values manipulate database queries.

**Attack:** A malicious transaction identifier or lookup value is crafted to alter a query's meaning.

**Mitigation:** Repository methods and parameterized query bindings are used instead of concatenating untrusted input into SQL or JPQL statements.

**Implementation:**

- `AccountRepository.java`
- `MerchantRepository.java`
- `AuditDecisionRepository.java`

The audit repository's time-based query uses parameter binding. No string-concatenated SQL was identified in the reviewed backend.

### IN-02 — Error-message information disclosure

**Threat:** Detailed exceptions expose internal implementation or persistence information.

**Attack:** A caller submits malformed JSON or invalid data and receives stack traces, database details, or internal class names.

**Mitigation:** Generic error responses are returned to clients. Detailed internal exception information is not exposed in API responses.

**Implementation:**

- `ApiExceptionHandler.java`
- `application.yml` — error details and binding errors are disabled in responses.

### IN-03 — Log injection and sensitive data exposure

**Threat:** Untrusted values in logs forge entries or expose transaction information.

**Attack:** A crafted reference field contains newline characters or misleading log content.

**Mitigation:** Avoid logging complete transaction payloads or user-controlled reference text. Logging should use controlled messages and avoid sensitive values.

**Implementation:**

- `ApiExceptionHandler.java` — limited validation logging and generic error handling.
- Application logging practices should continue to avoid raw transaction payloads.

### IN-04 — Reflected or stored input rendered unsafely

**Threat:** Untrusted transaction fields or audit values are rendered as executable content by the frontend.

**Attack:** A malicious reference string is later displayed by the SPA and interpreted as HTML or script.

**Mitigation:** The backend does not reflect raw submitted values in generic error responses. The consuming SPA must safely encode untrusted values and avoid unsafe HTML injection APIs.

**Implementation:**

- `ApiExceptionHandler.java`
- Frontend responsibility: framework-safe escaping and text rendering.

## 3. Data-integrity risks

\<!-- Document risks to the audit trail / decision record (tampering, replay, after-the-
&#x20;    fact rewrite) + your mitigation (immutable insert-only record, duplicate/replay
&#x20;    detection, etc.). -->

### DI-01 — Audit decision modification

**Threat:** An attacker or application defect changes a historical validation result.

**Attack:** A previously rejected transaction's audit record is altered to appear accepted.

**Mitigation:** Audit records are modeled as immutable application-level records. Entity fields have no setters, and persisted columns are configured as non-updatable.

**Implementation:**

- `AuditDecision.java`
- `AuditDecisionRepository.java`
- `ValidationService.java`

**Limitation:** Application-level immutability does not prevent privileged database users from modifying or deleting records. Database-level append-only enforcement and external audit storage are not demonstrated.

### DI-02 — Missing audit record

**Threat:** A validation outcome is returned without being recorded.

**Attack:** A transaction is accepted or rejected, but its decision is not persisted, undermining accountability.

**Mitigation:** The validation service records an audit decision for each evaluated outcome using a transactional service method.

**Implementation:**

- `ValidationService.java`
- `AuditDecision.java`
- `AuditDecisionRepository.java`

### DI-03 — Duplicate transaction replay

**Threat:** A previously submitted transaction is replayed to obtain repeated processing or inconsistent audit history.

**Attack:** A caller resubmits the same transaction identifier.

**Mitigation:** Duplicate/replay screening checks existing audit records by transaction identifier and rejects detected duplicates.

**Implementation:**

- `DuplicateVelocityRule.java`
- `AuditDecisionRepository.java` — `countByTransactionId`.

**Residual limitation:** Check-then-insert is not a database-enforced uniqueness guarantee under concurrent requests. The in-memory velocity tracker is process-local and resets on restart. A unique transaction identifier constraint and durable, concurrency-safe replay protection would strengthen this control.

### DI-04 — Rule configuration inconsistency

**Threat:** Rule state becomes invalid or differs from the registered validation engine.

**Attack:** A caller attempts to update a nonexistent rule or a missing configuration entry is treated as disabled.

**Mitigation:** Rule management validates registered identifiers. Missing configuration is initialized with an enabled default.

**Implementation:**

- `RuleService.java`
- `RuleConfig.java`
- `RuleConfigRepository.java`
- `DataSeeder.java`

## Residual risk & assumptions

<!-- What is explicitly out of scope or accepted as residual risk, and what assumptions
   the design relies on (e.g. network/transport security, auth handled upstream). -->

- Authentication and authorization are not demonstrated in the reviewed backend. Access to validation, decision history, and rule-management endpoints is assumed to be restricted by an upstream gateway or deployment layer. Rule-management endpoints require administrative authorization before production exposure.
- HTTPS/TLS, network segmentation, secrets management, and infrastructure hardening are deployment responsibilities and are not established by the reviewed application code.
- The H2 in-memory database is suitable for the current development configuration but does not provide durable production audit storage across application restarts.
- Application-level audit immutability does not prevent direct database tampering by privileged users.
- Duplicate detection and per-account velocity tracking are not fully durable or concurrency-safe. The velocity map is local to one application instance.
- Fraud scoring is a deterministic heuristic, not a trained fraud-detection model. It may produce false positives or false negatives.
- Availability protections such as rate limiting, request quotas, and denial-of-service defenses are not demonstrated.
- TVS produces validation decisions; enforcement of those decisions by the settlement system is outside the demonstrated implementation.
- The design assumes trusted server-side account and merchant configuration and appropriate operational controls over database and application access.

## Conclusion

The backend implements defenses against validation bypass, injection, and application-level audit tampering through server-side validation, authoritative repository lookups, ordered fail-closed rules, parameterized persistence access, generic error responses, and immutable audit entity design.

Remaining production concerns include endpoint authorization, durable and concurrency-safe replay prevention, infrastructure security, and database-level audit protection.
