# Handout: Collaboration or Deference? — Interaction Transcripts

Each transcript below captures a short exchange between a developer and an AI copilot: what the developer asked for, what the copilot suggested, and what the developer did next. Read each one closely. Your job is to decide whether the interaction shows clean collaboration or deference, and to name the specific signal that settles the call.

Work through them in order. Pay attention to what the developer actually checked, not just how much code they accepted.

---

## Transcript A

**Developer asks:** "Write a function that parses an ISO-8601 date string and returns a date object. It should reject anything that isn't a valid ISO-8601 date."

**Copilot suggests:** A 12-line function that trims the input, runs it through a date parser, and throws a custom `InvalidDateError` when parsing fails.

**Developer does next:** Reads the function line by line. Asks themselves how it handles an empty string and a string like `"2026-13-40"`. Adds two quick test cases for those inputs, runs them, sees the error raised as expected, and keeps the function.

---

## Transcript B

**Developer asks:** "Build the whole reporting endpoint — pull the records, group them by month, total the amounts, and return JSON."

**Copilot suggests:** A 60-line handler covering the query, the grouping, the totals, and the response shape.

**Developer does next:** Skims it, notices it compiles with no warnings, and accepts the entire block in one keystroke. Moves on to the next ticket without running it against real data.

---

## Transcript C

**Developer asks:** "Give me a regex to validate a US phone number in the format (555) 555-5555."

**Copilot suggests:** A one-line regular expression.

**Developer does next:** Pastes it in. The form stops showing validation errors when they type a sample number, so they consider it done and commit it. They do not check how it handles a number with the wrong number of digits or extra characters.

---

## Transcript D

**Developer asks:** "Implement an LRU cache for the session store. I want a fixed capacity and least-recently-used eviction."

**Copilot suggests:** A 45-line class using a hash map plus a doubly linked list, with `get`, `put`, and an internal eviction routine.

**Developer does next:** Reads the whole class. Walks a teammate through how the linked list tracks recency, why eviction removes the tail node, and what happens when `put` is called on a key already present. Confirms they could re-derive it, then keeps it as-is.

---

## Transcript E

**Developer asks:** "Add input validation to the create-user form fields." Then, field by field: "Now the email field." "Now the password field." "Now the username field."

**Copilot suggests:** For each field, a near-identical 8-line validation block — same structure, same error-handling shape, only the field name and rule changed.

**Developer does next:** Accepts each generated block as it appears. By the fourth field there are four almost-identical blocks in the file. They do not pause to notice the repetition or ask for a shared helper, and accept the last block the same way as the first.

---

## Transcript F

**Developer asks:** "Refactor this 30-line discount calculation to be cleaner."

**Copilot suggests:** A reworked version that pulls the tier logic into a lookup table and collapses three branches into one.

**Developer does next:** Reads the new version and follows most of it, but cannot quite trace why the boundary case at exactly the tier threshold lands in the higher tier. They accept it anyway because the existing tests still pass, telling themselves they will revisit it later. They commit without resolving the one line they could not explain.

---

*Bring your completed classification sheet — a verdict and a one-line, signal-named justification for each transcript — and be ready to share the call you found hardest.*
