# AI Collaboration Log — HarborFT Transaction Validation Service (TVS)

\<!--   TEMPLATE — apprentice deliverable (evidences OJL 6.c).   Record every point where you used AI assistance AND the specific INDEPENDENT   VALIDATION step you applied to its output. The competency is about validating, not   trusting: show at least one place where you CORRECTED or REJECTED AI output and why.   Add one "Entry" section per collaboration. Remove these comments as you go. -->

## Purpose

\<!-- One short paragraph: what this log is for and how it evidences OJL 6.c      (documented AI collaboration with independent validation). -->

This log documents how AI assistance was used during development and documentation of the HarborFT Transaction Validation Service. It records the assistance requested, the resulting suggestions or artifacts, and the independent checks performed before accepting the work. It demonstrates OJL 6.c by showing that AI-generated code, explanations, and documentation were evaluated against the actual source code, automated test results, runtime behavior, and project security requirements rather than accepted without verification.

## Log entries

### Entry 1 — Backend implementation and troubleshooting

\<!--
&#x20; \- Tool / prompt: what you asked the AI to do.
&#x20; \- AI output: what it produced (summarize or link to the artifact).
&#x20; \- Independent validation: how you checked it — read-for-correctness, ran the tests,
&#x20;   cross-checked the threat model, peer review, etc.
&#x20; \- Outcome: accepted as-is / corrected (describe the fix) / rejected (why).
\-->

**Tool / prompt:**
AI assistance was used to help implement and troubleshoot the Spring Boot backend, including validation rules, service behavior, persistence, and REST API functionality.

**AI output:**
Implementation guidance, code suggestions, troubleshooting explanations, and recommendations for testing the backend.

**Independent validation:**

- Reviewed the source code and its relationship to the existing project structure.
- Ran the Maven test suite.
- Reviewed test results and JaCoCo coverage.
- Started the backend and exercised API endpoints.
- Submitted transactions and checked the resulting decisions.
- Tested rule retrieval and rule updates.

**Outcome:**
Accepted after verification and corrections where necessary. The backend ultimately completed 107 tests with zero failures or errors, and the Maven verification process completed successfully.

### Entry 2 — Frontend implementation and API integration

**Tool / prompt:**
AI assistance was used to implement the React and TypeScript frontend components and connect them to the backend API.

**AI output:**
Guidance and implementation suggestions for the API client, transaction submission form, decisions table, and rules panel.

**Independent validation:**

- Reviewed the API client and confirmed that frontend network requests were centralized.
- Ran the Vitest test suite.
- Reviewed frontend coverage results.
- Ran the TypeScript compilation and Vite production build.
- Opened the frontend in a browser.
- Tested rule retrieval and updates.
- Submitted a valid transaction using seeded account and merchant identifiers.
- Confirmed that the accepted transaction appeared in the decisions table.

**Outcome:**
Accepted after testing. The frontend completed 36 tests with all tests passing. Coverage exceeded the 80% requirement across statements, branches, functions, and lines.

### Entry 3 — Correcting transaction test data

**Tool / prompt:**
AI assistance was used to troubleshoot transaction submissions that were being rejected during frontend-to-backend integration testing.

**AI output:**
Troubleshooting guidance focused on checking the submitted transaction data against the backend's validation behavior and seeded persistence records.

**Independent validation:**

- Inspected the backend data seeder.
- Compared submitted account and merchant identifiers against the actual seeded records.
- Confirmed that `acct-001` and `merch-001` were not valid seeded identifiers.
- Repeated the test using `ACC-ACTIVE` and `MERCHANT-GLOBAL`.
- Confirmed that the corrected transaction was accepted.

**Outcome:**
The test data was corrected. The successful transaction demonstrated that the backend was using trusted account and merchant records rather than accepting arbitrary identifiers supplied by the frontend.

### Entry 4 — Architecture and Threat Model cross-check

**Tool / prompt:**
AI assistance was requested to prepare the Architecture document describing the system components, transaction flow, security boundaries, and audit-decision handling.

**AI output:**
A completed Architecture draft describing the React frontend, Spring Boot backend, persistence layer, validation rules, and audit-decision records.

**Independent validation:**
The Architecture draft was compared against the actual Threat Model and implementation details.

The comparison highlighted important distinctions:

- Audit decisions have application/JPA-level immutability, not database-enforced or cryptographic tamper protection.
- Duplicate transaction detection does not guarantee complete replay protection under concurrent requests.
- Authentication, authorization, and production TLS protections have not been demonstrated.
- H2 in-memory persistence does not establish durable production audit storage.
- An accepted validation decision does not establish that a downstream settlement occurred.

**Outcome:**
The documentation was refined to distinguish implemented controls from residual risks. Claims suggesting stronger production security or audit protection were not retained without supporting evidence.

### Entry 5 — Evidence Map and coverage verification

**Tool / prompt:**
AI assistance was requested to map the capstone objectives to implementation artifacts, test results, and supporting documentation.

**AI output:**
A completed Evidence Map connecting OJL objectives 6.a, 6.b, and 6.c to backend, frontend, testing, documentation, and deployment evidence.

**Independent validation:**

- Compared the stated test counts against actual test results.
- Checked the backend and frontend coverage figures.
- Confirmed that the production builds completed successfully.
- Compared security claims against the Threat Model.
- Distinguished successful local builds from automated CI/CD deployment.
- Identified the need for additional workflow and deployment evidence before claiming automated deployment was complete.

**Outcome:**
The Evidence Map was revised to clarify that local builds do not prove automated CI/CD deployment. The Threat Model was also added as explicit supporting evidence of implemented security controls and acknowledged residual risks.

## Summary

AI assistance was useful for implementation guidance, troubleshooting, test planning, and preparing technical documentation. However, AI-generated suggestions and documentation were not treated as authoritative. Source code inspection, automated tests, coverage reports, production builds, live API testing, and cross-checking against the Threat Model provided independent validation.

One important lesson was that technically plausible documentation could overstate the actual security of the implementation. Comparing the Architecture and Evidence Map against the Threat Model helped identify and correct those claims. The final deliverables distinguish verified functionality from remaining security and deployment limitations.
