# Coverage reports (committed evidence)

The capstone requires a **tool-generated** coverage report committed in `docs/`. A
percentage typed into a document doesn't count.

## What goes here

```
docs/coverage/
  backend/    copy of backend/target/site/jacoco/   (open index.html)
  frontend/   copy of frontend/coverage/            (open index.html)
```

1. Run the full suite with coverage on (backend `mvn verify`, frontend with coverage enabled).
2. Copy each report folder into the matching folder here.
3. Commit it with a message that says the measured numbers, e.g.
   `Add coverage evidence: backend 86% line / 81% branch, frontend 84% line`.
4. Record the same numbers in `docs/quality-gates.md` Part B.

## Required `.gitignore` change

The starter's `.gitignore` ignores every folder named `coverage/`, which also hides this
one. Add these lines at the **end** of the root `.gitignore`:

```gitignore
# Allow committed coverage evidence
!docs/coverage/
!docs/coverage/**
```

Check it worked: `git status` should list the new files under `docs/coverage/`.
