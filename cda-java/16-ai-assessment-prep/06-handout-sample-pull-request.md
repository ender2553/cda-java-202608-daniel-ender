# Sample Pull Request to Review

> A teammate used a copilot to add three new API endpoints, a small greeting
> utility, and a config loader. The diff below is what they opened for review.
> Read it the way you would read any real pull request: against the existing
> codebase, not just against itself. Cite findings by **file and line number**.

---

**Pull request:** Add orders/reports endpoints, greeting helper, and user loader
**Branch:** `feature/ai-endpoints` → `main`
**Files changed:** 4

---

## `api/handlers.py`

```python
 1  from auth import verify
 2  from audit import audit_log
 3  from store import get_users, get_orders, get_reports
 4  from responses import error, ok
 5
 6
 7  def handle_users(req):
 8      if req.token is None or not verify(req.token):
 9          return error(401)
10      audit_log("users", req.user)
11      data = get_users()
12      return ok(data)
13
14
15  def handle_orders(req):
16      if req.token is None or not verify(req.token):
17          return error(401)
18      audit_log("orders", req.user)
19      data = get_orders()
20      return ok(data)
21
22
23  def handle_reports(req):
24      if req.token is None or not verify(req.token):
25          return error(401)
26      audit_log("reports", req.user)
27      data = get_reports()
28      return ok(data)
```

---

## `util/greeting.py`

```python
 1  class GreetingStrategy:
 2      def greet(self, name):
 3          raise NotImplementedError
 4
 5
 6  class FriendlyGreeting(GreetingStrategy):
 7      def greet(self, name):
 8          return f"Hello, {name}!"
 9
10
11  class GreeterConfig:
12      def __init__(self, strategy=None, uppercase=False, prefix=""):
13          self.strategy = strategy or FriendlyGreeting()
14          self.uppercase = uppercase
15          self.prefix = prefix
16
17
18  def build_greeter(config=None):
19      config = config or GreeterConfig()
20      return config.strategy
21
22
23  def welcome(name):
24      greeter = build_greeter()
25      return greeter.greet(name)
```

---

## `config/loader.py`

```python
 1  from os.path import exists
 2  from errors import ConfigError
 3
 4
 5  # Existing loader in this module (unchanged, shown for context):
 6  def load_config(path):
 7      if not exists(path):
 8          raise ConfigError(f"missing config: {path}")
 9      return _parse(path)
10
11
12  # New function added in this PR:
13  def load_user(path):
14      if not exists(path):
15          return None
16      return _parse(path)
```

---

## `requirements.txt`

```text
 1  requests==2.31.0
 2  pyyaml==6.0.1
 3  ujson==5.9.0
```

---

### Your task

Review this pull request as you would any other. List every smell you find,
tag each as **duplication**, **bloat / dead abstraction**, or **wrong-fit**,
cite the file and line numbers, name the risk it creates, and write the
corrective prompt you would send the copilot. Then rank your findings by risk.
