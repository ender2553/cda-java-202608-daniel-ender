# Worked Example: A Complete AI-Collaboration Record

**Lesson 6 · Model record.** This shows what a finished record looks like for a different change. It isn't the answer for *Sample Change to Document*.

---

## The change

A developer is adding invoice due dates to a billing form. They asked the copilot for a parser, and it returned this:

```python
from datetime import date
from dateutil import parser


def parse_due_date(value):
    # Parse the due date from the form; tolerate messy input.
    try:
        return parser.parse(value.strip(), fuzzy=True).date()
    except (ValueError, OverflowError):
        return date.today()
```

They kept part of it, rewrote the rest, and committed this:

```python
from datetime import date


def parse_due_date(value):
    """Parse an ISO-8601 date string; raise ValueError if `value` isn't one."""
    return date.fromisoformat(value.strip())
```

---

## The record, as a PR-description block

```markdown
### AI collaboration
- **Request:** Asked the copilot for `parse_due_date(value)` that turns an
  ISO-8601 date string from the billing form into a `date`, and raises an error for anything that isn't an ISO-8601 date.
- **Accepted (Accept/Reject):** Trimming whitespace before parsing, and returning a `date`
  rather than a `datetime`.
- **Rejected / rewrote (Accept/Reject):** Rejected `fuzzy=True` and the
  `date.today()` fallback, because both turn bad input ("pay by 2026-03-04 or else",
  "March 4") into a silent wrong due date instead of an error the form can show.
  Rewrote it with `date.fromisoformat`, which raises `ValueError`.
- **Verification:** Unit tests: "2026-03-04" and " 2026-03-04 " return
  date(2026, 3, 4); "2026-02-30", "March 4" and "" each raise ValueError.
  All 5 pass.
```

## The same record, as a commit footer

```text
Add ISO-8601 due-date parsing to billing form

AI-Request: parse_due_date(value): ISO-8601 string to date; error on non-ISO input
AI-Accepted: whitespace trim; returns date, not datetime
AI-Rejected: fuzzy=True and the date.today() fallback; reason: both turn bad
  input into a silent wrong due date instead of an error
AI-Verified: 5 unit tests (2 valid, impossible date, "March 4", empty) pass
```

---

## Why this record works

- **Request:** a reviewer can tell exactly what was asked, in one sentence.
- **Accepted:** names specific kept pieces, not "the rest".
- **Rejected:** each rejection names a **risk** (a silent wrong due date), not a preference. This is the part a reviewer finds most convincing.
- **Verification:** names the actual inputs tested and the result. Compare that with "tested it, works".
- **Length:** it fits in a PR description without trimming.
