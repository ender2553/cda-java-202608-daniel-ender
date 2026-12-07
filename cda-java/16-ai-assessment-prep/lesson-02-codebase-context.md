# Codebase Context: What the Project Already Has

**Lesson 2 · Companion to** *Handout: An Over-Broad Prompt and the Output It Produced*

The registration endpoint will be added to an existing service. The project already has these helpers and conventions. Use them when you write your scoped requests ("use the existing …") and when you plan how to verify each piece ("diff against …").

---

## `security/passwords.py`: the project's password helper

```python
import bcrypt


def hash_password(plain: str) -> str:
    """Return a bcrypt hash of `plain` as a UTF-8 string, ready to store."""
    return bcrypt.hashpw(plain.encode("utf-8"), bcrypt.gensalt()).decode("utf-8")
```

---

## `repos/users_repo.py`: the existing query pattern

Every query in the project goes through a repository function like this one, which uses **parameterized** SQL (`%s` placeholders). Nobody builds SQL by joining strings.

```python
def find_by_email(conn, email):
    """Return the user row for `email`, or None if no such user exists."""
    with conn.cursor() as cur:
        cur.execute("SELECT id, email, name FROM users WHERE email = %s", (email,))
        return cur.fetchone()
```

---

## `handlers/response.py`: how every handler returns

```python
def respond(status, body):
    return {"status": status, "body": body}
```

Project conventions:

- Validation errors return **400** with `{"errors": [...]}`, one message per failed rule.
- A conflict, such as an email that's already registered, returns **409**.
- A response body never includes a password or a password hash.
- Handlers get a connection from `db.get_connection()` and pass it to repository functions.

There's **no existing helper for inserting a user**. Saving the user is new code, and it should follow the `find_by_email` pattern.

---

## `tests/`: how tests are organized

- **One test function per behavior**, named for that behavior. For example: `test_rejects_missing_email`, `test_returns_409_for_duplicate_email`.
- Tests that touch the database use the `db_conn` fixture, which rolls back after each test.
