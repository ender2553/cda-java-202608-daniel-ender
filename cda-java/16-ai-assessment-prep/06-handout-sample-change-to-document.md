# Sample Change to Document

*Optional provided example.* Use this if you do not have a real AI-assisted change handy. Everything you need to write a complete collaboration record — the request, the copilot's output, and enough context to make an accept/reject decision and verify it — is below. You may also use your own change instead; this is just a fallback.

---

## The Situation

You are adding a small helper to a user-management service. The app needs a function that builds a password-reset link by combining a base URL with a token, and it must reject anything that is not a valid, http(s) URL so a malformed or attacker-supplied base can never be turned into a live link.

You asked your copilot for the helper. Here is the prompt you gave it and the code it returned.

### Your prompt to the copilot

> Write a Python function `build_reset_link(base_url, token)` that validates `base_url` is a proper http or https URL and returns `base_url` with `?reset_token=<token>` appended. Reject anything that isn't a valid URL.

### The copilot's output

```python
import re

def build_reset_link(base_url, token):
    # Validate the base URL looks like an http(s) address.
    if not re.match(r"https?://", base_url):
        # Not a valid URL — fall back to the production default
        # so the caller always gets a usable link.
        base_url = "https://app.example.com"

    return f"{base_url}?reset_token={token}"
```

---

## What to Notice Before You Write Your Record

A few things in this output are worth a deliberate decision. As you read, decide for each piece whether you would **accept**, **patch**, or **reject** it — and be ready to say *why* in plain language.

- The overall shape — a validate-then-build helper, with the validation happening before the link is assembled — is reasonable and matches what you asked for.
- The regex `https?://` only checks that the string *starts with* `http://` or `https://`. It anchors nothing else.
- The "not a valid URL" branch does **not** reject the bad input. It silently swaps in a hardcoded default URL and keeps going, so the caller never learns the input was invalid.
- The `token` is dropped straight into the URL with no encoding.

---

## Your Task

Write one complete AI-collaboration record for this change using the reusable three-slot format:

- **Request** — what you asked the copilot for (one or two sentences).
- **Accept/Reject** — name at least one element you accepted, and at least one element you **rejected or rewrote**, with the reason for the rejection stated as a reasoned judgment.
- **Verification** — describe a concrete check you would run to confirm the kept code works and is safe: a unit test, a manual trace of a specific value, or an edge case.

Save your finished record in a form that could attach to a pull request — a PR-description block or a commit footer.
