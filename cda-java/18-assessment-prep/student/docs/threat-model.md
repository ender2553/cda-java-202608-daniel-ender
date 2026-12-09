# Threat Model — HarborFT Transaction Validation Service (TVS)

<!--
  TEMPLATE — apprentice deliverable.
  Document the security risks YOUR implementation defends against. Organize them into
  the three categories the capstone calls out: validation bypass, injection, and data
  integrity. For each risk, state the threat, the realistic attack, and your mitigation
  intent (and where in the code it lives). A STRIDE-informed lens is fine.
  Remove these HTML comments as you fill each section in.
-->

## Scope and assets

<!-- What is the TVS protecting? Name the assets (the validation decision, the
     transaction data, the immutable audit record, service availability) and the trust
     boundaries (browser <-> REST API, REST API <-> data layer, TVS <-> settlement). -->

## Methodology

<!-- Briefly describe how you enumerated risks (e.g. STRIDE per boundary) and how each
     risk maps to a mitigation in your build. -->

## 1. Validation-bypass risks

<!-- Document each way an attacker could get a bad transaction APPROVED (e.g. disabling
     a rule, fail-open defaults, missing server-side authority) + your mitigation. -->

## 2. Injection risks

<!-- Document injection vectors (SQL/JPQL, log injection, reflected input in errors) +
     how your code neutralizes them (parameterized queries, no string-concatenated SQL,
     generic error messages, output escaping in the SPA). -->

## 3. Data-integrity risks

<!-- Document risks to the audit trail / decision record (tampering, replay, after-the-
     fact rewrite) + your mitigation (immutable insert-only record, duplicate/replay
     detection, etc.). -->

## Residual risk & assumptions

<!-- What is explicitly out of scope or accepted as residual risk, and what assumptions
     the design relies on (e.g. network/transport security, auth handled upstream). -->
