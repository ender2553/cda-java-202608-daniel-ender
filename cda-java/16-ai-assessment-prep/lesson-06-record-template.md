# AI-Collaboration Record: Reusable Template

**Lesson 6 · Individual exercise** · Use with your own change, or with *Sample Change to Document*

Name: ______________________________________________

A record has three slots. Keep each line to **one or two sentences**: enough for a reviewer to trace what happened, and short enough to attach to a pull request without trimming. Don't paste a chat log.

| Slot | What goes in it | What's not enough |
|---|---|---|
| **Request** | What you asked the copilot for, or what it offered without being asked | "Used AI for this." |
| **Accept / Reject** | What you kept, plus **at least one** thing you rejected or rewrote, and why: "Rejected X because it would cause Y." | Recording only what you kept. With no rejection, it reads like blind acceptance. |
| **Verification** | The concrete check: which test, which traced value, which edge case, and what result you saw | "Looked fine." "Tested it." |

## Draft your record

**Request**

<div class="box short"></div>

**Accept / Reject**

<div class="box"></div>

**Verification**

<div class="box"></div>

## Re-read it as the reviewer

Before you save it, check each item. Fix anything you can't tick.

- ☐ A reviewer who wasn't there can tell what was asked.
- ☐ At least one kept element is named specifically, not just "the rest".
- ☐ At least one rejected or rewritten element is named, **with a reason that names a concrete consequence**, not a preference.
- ☐ The verification names a real check (a test, a traced value or an edge case) and the result you got.
- ☐ Each line is one or two sentences, and the whole record fits in a PR description.

## Save it where a reviewer will see it

The format fixes **what** you capture, not **where** it goes. Pick one form.

**Form A: a block in the PR description**

```markdown
### AI collaboration
- **Request:** <what you asked for, 1–2 sentences>
- **Accepted (Accept/Reject):** <what you kept>
- **Rejected / rewrote (Accept/Reject):** <what you changed or declined> because <the risk>
- **Verification:** <test / trace / edge case> showed <result>
```

**Form B: a commit-message footer**

```text
<subject line of the change>

<body describing the change>

AI-Request: <what you asked for>
AI-Accepted: <what you kept>
AI-Rejected: <what you changed or declined>; reason: <the risk>
AI-Verified: <test / trace / edge case> showed <result>
```

Keep this record. You'll present and defend it in Lesson 7.
