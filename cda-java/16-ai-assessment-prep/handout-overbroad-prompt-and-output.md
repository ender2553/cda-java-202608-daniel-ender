# Handout: An Over-Broad Prompt and the Output It Produced

Use this handout as the starting material for the re-scope exercise. It shows a single broad prompt and the sprawling block the copilot returned for it. Read the output, try to narrate it back, and mark every spot where you stall.

---

## The Prompt

> "Build the whole user-registration endpoint: validate the input, hash the password, check for a duplicate email, save the user, and write tests for all of it."

---

## What the Copilot Returned

```python
import re
import bcrypt
from db import get_connection


def register_user(request):
    body = request.json or {}

    # pull fields off the body
    email = body.get("email")
    password = body.get("password")
    name = body.get("name")
    errors = []
    if not email:
        errors.append("email is required")
    if not name:
        errors.append("name is required")
    if not password:
        errors.append("password is required")
    if email and not re.match(r"[^@]+@[^@]+\.[^@]+", email):
        errors.append("email is not valid")
    if password and len(password) < 12:
        errors.append("password must be at least 12 characters")
    # also reject some obviously weak ones
    if password in ("password123456", "123456789012", "qwertyuiopas"):
        errors.append("password is too common")
    if errors:
        return {"status": 400, "body": {"errors": errors}}

    conn = get_connection()
    cur = conn.cursor()

    # see if this email is already taken
    cur.execute("SELECT id FROM users WHERE email = '" + email + "'")
    existing = cur.fetchone()
    if existing is not None:
        return {"status": 409, "body": {"error": "email already registered"}}

    # hash the password before storing it
    salt = bcrypt.gensalt()
    hashed = bcrypt.hashpw(password.encode("utf-8"), salt)

    # store the new user
    cur.execute(
        "INSERT INTO users (email, name, password_hash, created_at) "
        "VALUES (%s, %s, %s, NOW()) RETURNING id",
        (email, name, hashed.decode("utf-8")),
    )
    new_id = cur.fetchone()[0]
    conn.commit()
    cur.close()
    conn.close()

    # build the response, stripping the hash back out
    user = {"id": new_id, "email": email, "name": name}
    return {"status": 201, "body": {"user": user}}


# tests

def test_registration():
    bad = register_user(FakeRequest({"email": "nope", "password": "x"}))
    assert bad["status"] == 400

    good = register_user(
        FakeRequest(
            {"email": "a@b.com", "name": "A", "password": "longenoughpass!"}
        )
    )
    assert good["status"] == 201
    # second time should collide
    dupe = register_user(
        FakeRequest(
            {"email": "a@b.com", "name": "A", "password": "longenoughpass!"}
        )
    )
    assert dupe["status"] == 409


class FakeRequest:
    def __init__(self, json):
        self.json = json
```

---

## Before You Decompose

As you read the block above, narrate it back to your partner in your own words and mark where you stall. A few honest questions to sit with:

- The validation rules, the duplicate check, the hashing, the database writes, and the response shaping all live in one function. Can you hold all of those in your head at once well enough to say each is correct?
- Are the validation rules the ones you actually intended, or just the ones that happened to appear? Is the list complete?
- The duplicate-email lookup and the insert build SQL one way; the conventions in the rest of your codebase may do it another. Does this match the pattern you already trust?
- The single test function exercises validation, a successful save, and a collision all at once. If it failed, would you know which concern broke?
- Where does the response come from, and are you sure nothing sensitive rides along in it?

Every spot where you stalled is a seam. In the exercise you will cut along those seams into a sequence of scoped requests, predict the smaller output each would produce, and write down exactly how you would check each one before accepting it.
