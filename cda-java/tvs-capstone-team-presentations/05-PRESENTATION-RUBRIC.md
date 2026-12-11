# TVS Capstone Team Presentation: Rubric

Each team is scored as a team. Individual participation is checked separately (Section 2).

## 1. Team score (24 points)

| Criterion | 4: Exceeds | 3: Meets | 2: Approaching | 1: Not yet |
|-----------|------------|----------|----------------|------------|
| **Technical accuracy** | Every claim matches the code and docs; subtle points (rule order, fail-closed defaults, gate wiring) are correct | Claims are accurate with at most a minor slip | Several inaccuracies, or important simplifications that mislead | Major misunderstandings of how the system works |
| **Evidence** | Every key claim is backed by a real artifact (code, test, report, CI run, doc) shown live or on a slide, including a working live element (or a calm switch to its fallback) | Most key claims are backed by artifacts | Mostly assertions; little real evidence | No artifacts shown |
| **Reasoning & trade-offs** | Explains *why* for each decision, compares alternatives, and the "How we differed" slide reaches a justified conclusion | Explains *why* for the main decisions; "How we differed" slide present | Mostly describes *what*, rarely *why* | No reasoning offered |
| **Clarity for a mixed audience** | A non-developer can follow the whole story; terms defined; visuals carry the message | Main story is clear; most terms defined | Hard to follow without a technical background | Unclear even to developers |
| **Team coordination** | Clean handoffs in and out, no overlap with other teams, smooth transitions between speakers, on time | Handoffs present; minor overlap, or up to 2 minutes over | Handoffs missing or overlap with another team; more than 2 minutes over (teams are stopped at 17 minutes) | No coordination evident |
| **Q&A** | Accurate, concise answers; admits limits honestly and says what they'd do next | Mostly accurate answers; some hesitation | Vague or partly inaccurate answers | Unable to answer basic questions |

**Team-specific expectations** (used when scoring *Technical accuracy* and *Evidence*):

| Team | Must include |
|------|--------------|
| All | A live element (or its fallback) and a "How we differed" slide |
| 1 | The six reason codes, the three trust boundaries, at least one risk per threat category, the fail-closed and insert-only-audit decisions |
| 2 | At least two rules shown in code, the engine loop, the audit write, a live demo with at least three distinct outcomes (accept + two reason codes) |
| 3 | Threat → test traceability across all three categories, coverage for both services, the pipeline gate model, one AI-validation example, residual risks |

## 2. Individual participation (complete / incomplete)

Each team member must:

- [ ] Present at least one section
- [ ] Answer, or contribute to, at least one Q&A question
- [ ] Appear on the Team Planning Worksheet with a named role
