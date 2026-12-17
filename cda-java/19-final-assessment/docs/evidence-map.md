# Evidence Map — HarborFT Transaction Validation Service (TVS)

## How to Read This Map

This Evidence Map connects the capstone objectives to implementation artifacts, test results, and supporting documentation. Evidence reflects the functionality demonstrated in the current project. Items not verified through implementation or testing are identified as limitations rather than completed controls.

## Primary Deliverable Mapping

### 6.a — Use CI/CD to securely package and deploy backend and frontend services.

**Evidence:**
- Backend Maven production build completed successfully.
- Backend JAR packaged: `transaction-validation-service-1.0.0.jar`.
- Frontend TypeScript compilation and Vite production build completed successfully.
- Frontend-to-backend integration tested locally.
- Backend and frontend communicate through the documented REST API.

**Status and limitation:**

Local packaging and build success are verified. Automated CI/CD execution and deployment are not established by the available evidence. A CI/CD workflow and deployment records are needed to demonstrate this objective fully.

### 6.b — Achieve greater than 80% coverage through unit, regression, and security tests.

**Evidence:**

Backend:
- 107 tests passed.
- Zero failures or errors.
- JaCoCo coverage verification passed.

Frontend:
- 36 tests passed.
- Statement coverage: 98.86%.
- Branch coverage: 94.68%.
- Function coverage: 95.23%.
- Line coverage: 98.86%.

Additional verification:
- Backend API endpoints tested.
- Transaction acceptance and rejection tested.
- Rule configuration updates tested.
- Frontend components tested for loading, error, empty, and successful states.
- Live frontend-to-backend transaction submission verified.

**Status:**

The available automated test and coverage results exceed the 80% threshold. These results demonstrate test coverage, but should not be interpreted as proof that every security threat has been eliminated.

### 6.c — Document AI collaboration with independent validation of AI-generated work.

**Evidence:**
- AI assistance used during implementation, troubleshooting, and code review.
- Generated suggestions independently checked against project requirements and source code.
- Backend and frontend automated tests executed.
- Coverage reports reviewed.
- Production builds completed.
- Live API and frontend integration tested.
- Threat Model and Architecture documents reviewed against the demonstrated implementation.

**Status:**

AI assistance was supplemented by independent technical verification. An AI collaboration record should document representative contributions, the developer's decisions, and the evidence used to validate the resulting work.

## Supporting Evidence

| Artifact | Purpose |
|---|---|
| Backend source code | Demonstrates validation rules, services, API endpoints, and persistence. |
| Frontend source code | Demonstrates the operator interface and API integration. |
| Backend Maven build output | Demonstrates successful backend compilation and packaging. |
| JaCoCo report | Demonstrates backend test coverage. |
| Frontend Vitest report | Demonstrates frontend tests and coverage. |
| Frontend production build output | Demonstrates successful frontend compilation and packaging. |
| Live integration screenshots | Demonstrate transaction submission, decisions, and rule management. |
| Threat Model | Documents validation-bypass, injection, and data-integrity threats, implemented controls, and residual risks. |
| Architecture document | Describes components, transaction flow, trust boundaries, and audit-decision handling. |
| AI collaboration record | Documents AI contributions and independent validation. |
| CI/CD workflow and deployment records | Needed to demonstrate automated packaging and deployment. |

## Security Evidence Limitations

The current implementation and evidence should not be interpreted as demonstrating complete production security.

The Threat Model identifies important limitations, including:

- Production authentication and authorization have not been established.
- HTTPS/TLS and infrastructure-level protections have not been demonstrated.
- Audit-decision records have application/JPA-level immutability, not database-enforced or cryptographic tamper protection.
- Duplicate transaction detection does not establish complete replay protection under concurrent requests.
- H2 in-memory persistence does not demonstrate durable production audit storage.
- No separate downstream settlement enforcement has been demonstrated.

These limitations are documented to distinguish implemented protections from controls requiring additional implementation or deployment evidence.

