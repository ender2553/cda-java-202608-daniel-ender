# Annotation Sheet: Red-Flag Hunt

**Lesson 3 · Pair exercise** · Use with *Sample Pull Request to Review*

Pair names: ______________________________________________

One partner reads the diff aloud while the other fills in this sheet. **Switch roles halfway through.** Read each function against the code around it, not just on its own.

**Categories:** **DUP** = duplication · **BLOAT** = bloat / dead abstraction · **FIT** = wrong-fit (it doesn't match how the rest of the codebase works)

## Part 1: Findings

| # | Category (DUP / BLOAT / FIT) | Evidence (`file`, line range) | Risk it creates (the actual consequence) | Corrective prompt you'd send the copilot | Risk rank |
|---|---|---|---|---|---|
| 1 | &nbsp; | &nbsp; | &nbsp;&nbsp; | &nbsp;&nbsp; | &nbsp; |
| 2 | &nbsp; | &nbsp; | &nbsp;&nbsp; | &nbsp;&nbsp; | &nbsp; |
| 3 | &nbsp; | &nbsp; | &nbsp;&nbsp; | &nbsp;&nbsp; | &nbsp; |
| 4 | &nbsp; | &nbsp; | &nbsp;&nbsp; | &nbsp;&nbsp; | &nbsp; |
| 5 | &nbsp; | &nbsp; | &nbsp;&nbsp; | &nbsp;&nbsp; | &nbsp; |
| 6 | &nbsp; | &nbsp; | &nbsp;&nbsp; | &nbsp;&nbsp; | &nbsp; |

> A finding is complete only when it has a corrective prompt, and the prompt must fix the smell without creating a new one. Spelling, formatting and naming don't count as red flags here.

## Part 2: Rank by risk

Number your findings in the **Risk rank** column, with 1 as the riskiest. For each finding, ask: what's the worst thing that could happen after this ships, and how soon would anyone notice?

**Why is #1 the riskiest? (one sentence):**

<div class="box short"></div>

## Part 3: Checklist lines to carry forward

Write one or two lines your pair would apply to **any** AI-generated pull request, including one you've never seen before. Add them to your *Red-Flag Checklist Card* after the debrief.

| The tell (what you'd notice) | The corrective move |
|---|---|
| &nbsp;&nbsp; | &nbsp;&nbsp; |
| &nbsp;&nbsp; | &nbsp;&nbsp; |
