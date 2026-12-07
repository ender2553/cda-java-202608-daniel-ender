# Decomposition Worksheet: Re-scope the Prompt

**Lesson 2 · Pair exercise** · Use with *Handout: An Over-Broad Prompt and the Output It Produced* and *Codebase Context*

Pair names: ______________________________________________

> **Original prompt:** "Build the whole user-registration endpoint: validate the input, hash the password, check for a duplicate email, save the user, and write tests for all of it."

## Part 1: Narrate it back and mark your stalls

Take turns narrating the copilot's output in your own words. Each time you can't explain a part, write down where it is and what you couldn't explain.

| Where (line or code) | What we couldn't narrate or confirm |
|---|---|
| &nbsp; | &nbsp; |
| &nbsp; | &nbsp; |
| &nbsp; | &nbsp; |
| &nbsp; | &nbsp; |

## Part 2: Decompose into scoped requests

Write 4–6 requests. Each one covers **exactly one concern**, so no "validate and save" steps. Cut each boundary because you can check that piece on its own, not to make the pieces a certain size.

| # | Scoped request (the prompt you would send) | The one concern | Predicted output (its shape and rough size) | How you'll verify before accepting (**read**, **diff** or **test**, and exactly what) |
|---|---|---|---|---|
| 1 | &nbsp;&nbsp; | &nbsp; | &nbsp; | &nbsp;&nbsp; |
| 2 | &nbsp;&nbsp; | &nbsp; | &nbsp; | &nbsp;&nbsp; |
| 3 | &nbsp;&nbsp; | &nbsp; | &nbsp; | &nbsp;&nbsp; |
| 4 | &nbsp;&nbsp; | &nbsp; | &nbsp; | &nbsp;&nbsp; |
| 5 | &nbsp;&nbsp; | &nbsp; | &nbsp; | &nbsp;&nbsp; |
| 6 | &nbsp;&nbsp; | &nbsp; | &nbsp; | &nbsp;&nbsp; |

> "Looks right" and "I'll read it carefully" aren't verification methods. Name the actual check: which rule you'd read against which requirement, which helper you'd diff against, or which test you'd run and what result you'd expect.

## Part 3: Defend one boundary

Choose one place where you cut. Explain why each piece on either side can be narrated and checked on its own.

**Boundary between request # ___ and # ___:**

<div class="box"></div>

<div class="pagebreak"></div>

## Part 4: Same feature, smaller review

Tick each part of the original prompt and write which request(s) cover it. If a part has nowhere to go, the decomposition dropped something.

| Original concern | Covered by request # |
|---|---|
| ☐ Validate the input | &nbsp; |
| ☐ Hash the password | &nbsp; |
| ☐ Check for a duplicate email | &nbsp; |
| ☐ Save the user | &nbsp; |
| ☐ Write tests | &nbsp; |
