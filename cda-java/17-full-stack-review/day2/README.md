# PeerPay, Day 2: sign in, tokens and who may do what

PeerPay is a small, fictional peer-to-peer payments app. It uses no real money and no real people. You build it over three days to learn how to write secure code at every layer: database, back end, and browser. Day 1 made registration safe. Today you add the lock on the door and study how it works: login, signed tokens, roles, and "you can only see your own things".

**One project folder for all three days.** It is the same folder you opened on Day 1. Each day's starter and solution arrives as a git tag in it (see "Taking a later snapshot, or catching up" below). Your `.env` file stays.

**Which snapshot am I in?**
- **Starter** (`day2-starter`, what you get before class). Today is mostly a walkthrough.
  - **Already in your starter:** most of the Day 2 code. Your instructor walks you through it on the shared screen. Open the same file in your editor and read along; there is nothing to type for these parts.
  - **What you type:** four blocks, each marked `// TODO D2-Lnn` (see "The four blocks you type" below). Your instructor writes them live, and you type along from the screen. If your instructor pastes a block to save time, you can watch it instead of typing it. Checks that need that block then show a 401 or 501: that is expected, and you get the code after class.
  - **What to expect before you finish:** the app still starts. Login answers 501 "This feature isn't built yet." and every protected page answers 401.
- **Solution** (`day2-solution`, released after class): the finished code. If you are reading this in the solution, the code is complete: read it, run it, and compare it with your own work. Comments that start with `// LIVE` (followed by BEGIN, END or STUB) mark the blocks typed live in class (Day 1 and the four Day 2 blocks); ignore them.

### The four blocks you type

| Block | File | Method |
|---|---|---|
| D2-L02 | `src\main\java\com\peerpay\security\JwtConfig.java` | `jwtDecoder` |
| D2-L03 | `src\main\java\com\peerpay\security\SecurityConfig.java` | `securityFilterChain` |
| D2-L05 | `src\main\java\com\peerpay\service\AuthService.java` | `login` |
| D2-L07 | `src\main\java\com\peerpay\security\CurrentUser.java` | `id` |

In IntelliJ, **View, Tool Windows, TODO** lists all four. Replace the `// TODO` line and the stand-in line under it with the code on the shared screen.

**Reading along.** To open the file your instructor is showing, press Shift twice, type the file name (for example `JwtService`), and press Enter. Then press Ctrl+F and type the method name your instructor says. Say "there" in chat when you have it.

**Names in code comments.** FR = functional requirement, NFR = non-functional requirement, T = threat number in the project's threat table (for example `T17`). References like "Architecture 1.2" or "UI-Spec 4.0" point to the course design documents; you do not need them.

**Errors are normal.** Red text, a failed step or a typo on the first try is part of the day, not a sign you did something wrong. Read the first `ERROR` line, check the list "Messages that look alarming but are expected" below, and then ask.

## What Day 2 covers

- Login with a handle and password, and a signed token (JWT) that proves who you are.
- Checking that token on every request, with the algorithm pinned so forged tokens fail.
- Login hardening: one generic error for every failure, and a lock after five wrong passwords.
- Roles: who may call which URL, and a second lock inside the admin code.
- "My own things only": your id comes from the token, never from the request.
- A login page and a session that ends cleanly. The hidden Admin link is only a convenience; the server decides.

**There is no database work today.** Every table, column and grant already exists from Day 1. Your database, your demo passwords and your `.env` are used as they are.

## Start here

1. **Did you finish Day 1 Setup on this computer?** Then go to "Taking a later snapshot, or catching up" below. Your `.env` already holds both values, and the roles and database exist.
2. **Strongly recommended before class:** with the app set up, run `mvn -q test -Dtest=RepositoryCheck` in IntelliJ's terminal, from the project folder. It exits 0 (no red `BUILD FAILURE`) when your database and the `peerpay_app` password are right. A failure here is much easier to fix today than in class.
3. **New to the course, or on a new computer?** Do the "Setup (first time only)" section at the bottom of this page first (about 45 minutes: ask your instructor for a setup call first), then come back here.

## Check your `.env` (30 seconds)

Open `.env` (next to `pom.xml`) **after you stop screen sharing**. It must hold two lines, each with a real value after the `=`:

- `PEERPAY_DB_PASSWORD=` the password of the `peerpay_app` role.
- `PEERPAY_JWT_SECRET=` the key that signs your tokens. You generated it on Day 1, and today is the first day the app reads it.

If `PEERPAY_JWT_SECRET` is missing, still says `replace-with-generated-secret`, or is empty, make one now.

**Generate the JWT secret.** Open IntelliJ's terminal (Alt+F12). This command prints one random value of 44 characters ending in `=`. It is plain text on purpose, so it is not a button: type or paste it and press Enter.

Windows PowerShell:
```text
$b = New-Object byte[] 32; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```
Git Bash (if that is your terminal):
```text
openssl rand -base64 32
```
Paste the value after `PEERPAY_JWT_SECRET=` in `.env` (no spaces, no quotes) and save. Never paste it into chat, a screenshot or an online tool.

> **Looks alarming, is expected: the app refuses to start without a good secret.** If the secret is wrong, start-up stops with `APPLICATION FAILED TO START` and one of these `Reason:` lines. No secret value is ever printed.
> - `PEERPAY_JWT_SECRET is not set ...` (empty, or the `.env` line is missing)
> - `PEERPAY_JWT_SECRET is not valid Base64. Generate one with the README step 'Generate the JWT secret'.` (you left the placeholder, or typed a word)
> - `PEERPAY_JWT_SECRET is too short: it must decode to at least 32 bytes. ...` (you pasted only part of it)
>
> Afterwards Maven adds `[ERROR] Failed to execute goal ... spring-boot-maven-plugin ... exit code: 1` and some help links. That is just Maven reporting the same stop. Do not read that first `ERROR` line (it can be an empty line from the failure reporter): read the `Description:` and `Reason:` lines above it.
>
> Fix: generate a new value (above), paste it after `PEERPAY_JWT_SECRET=`, save, and run again.

## Taking a later snapshot, or catching up

Each day's starter and solution is a **tag**: a named snapshot of the whole project, kept in the shared git repository. The tags are `day1-starter`, `day1-solution`, `day2-starter`, `day2-solution`, and so on. `git fetch --tags` downloads the list of tags. `git reset --hard <tag-name>` makes your folder match one of them.

**Today you take `day2-starter` before class, when your instructor says it is ready.** It already contains the finished Day 1 code, so you lose nothing you need.

**During class there is no catch-up step.** If you fall behind, keep following the shared screen and watch. After class take `day2-solution` to see the finished code. The next morning's Day 3 starter already contains the finished Day 2, so you start level.

In IntelliJ's terminal (Alt+F12), opened in the folder that holds `pom.xml` (the path in the prompt shows it), type these two lines. They are plain text on purpose, because the second one throws away your local changes:

```text
git fetch --tags
git reset --hard <tag-name>
```

Replace `<tag-name>` with the tag you were told, for example `day2-starter` now or `day2-solution` after class. Then, in the Maven tool window (right edge, the `m` icon), click Reload All Maven Projects.

- **You will know it worked** when the second command prints `HEAD is now at ...`.
- **`unknown revision`** (or `ambiguous argument`) means that tag has not been published yet. Wait for your instructor's message, then run `git fetch --tags` again.
- `git reset --hard` replaces the tracked project files and discards any edits you made to them, by design. If you want to keep your own version of a file, copy it somewhere else first.
- Do not run `git clean`. It deletes files that git does not track, and `.env` is one of them.
- **Your `.env` stays.** Git ignores it, so switching snapshots never touches it.
- You never commit in this project. Right after you take a snapshot, `git status` reads `On branch main` and `nothing to commit, working tree clean`. While you type, it lists the files you changed, but it must never list `.env`. If it does, stop and tell your instructor.

## Your demo users

Day 1 created five fictional users and showed you their passwords once, in pgAdmin's Messages tab. You use them today:

| Handle | Role | Password |
|---|---|---|
| `demo_admin` | ADMIN | the password on the `demo_admin` line |
| `demo_alice`, `demo_bob`, `demo_carol`, `demo_dave` | USER | the password on the `demo_alice, demo_bob, demo_carol, demo_dave` line (all four share it) |

**Lost the passwords?** In pgAdmin, right-click `peerpay_demo`, choose Query Tool, open `db\03-seed.sql` (File, Open File) and run the whole file with F5. Read the new passwords in the **Messages** tab and write them down. The old ones stop working and nobody's balance changes.

Every account has a balance of **$0.00** today, for everyone. Moving money arrives on Day 3.

## Build and run

Use the Maven tool window. Lifecycle, double-click **package** to build. Plugins, spring-boot, double-click **spring-boot:run** to run (stop it with the red square in the Run window; stopping a run in a terminal with Ctrl+C can print `Process terminated with exit code: -1`, which is expected). Or use `mvn` in IntelliJ's terminal, from the project folder:

```powershell
mvn -q package
mvn -q spring-boot:run
```

A terminal's `mvn` uses the Java that your computer's `JAVA_HOME` names, which may be newer than 17. Run `mvn -v` once. If it does not say `Java version: 17.x`, either run this once in that terminal tab (put the JDK 17 folder shown in File, Project Structure, SDKs between the quotes), or use the Maven tool window, which uses the project JDK when Runner JRE is "Use Project JDK" (Setup step 2):
```text
$env:JAVA_HOME = '<JDK 17 folder>'
```

You will know it worked when the log says `Started PeerPayApplication in ... seconds`. Open http://127.0.0.1:8085. After you change a `.java`, `.js` or `.html` file, stop and run it again.

> **Looks alarming, is expected: start-up lines and silence.** The log is a stream of `INFO [cid=none] ...` lines (`cid` is the correlation id: a short code the server gives each request so its log lines can be matched to it. It exists only during a request). There is no `Using generated security password` line, because we define our own security rules. `mvn -q` means quiet, but `mvn -q package` still runs the tests, so expect a few hundred lines: `INFO` lines, a `HV000001: Hibernate Validator` version line, some `WARN ... PageNotFound Request method 'GET' is not supported` lines, and a few deliberate `ERROR ... Unexpected error` stack traces (an `IllegalStateException` mentioning `com.peerpay.Secret`) from tests that throw on purpose. The check is the exit code: `$LASTEXITCODE` in PowerShell should print `0`. You will see `HikariPool-1 - Starting...` on your first request that needs the database, not at start-up.

> **Looks alarming, is expected: a 500 on your first login with `password authentication failed for user "peerpay_app"` in the log.** The database password in `.env` does not match the password of the `peerpay_app` role in pgAdmin. Fix: in pgAdmin right-click the role, Properties, Definition, set the Password to the `.env` value, Save, restart the app.

If you changed the Maven JDK, remember it must be JDK 17 (Setup step 2).

## Checking your work

You can check with the browser, and with a few PowerShell lines. In IntelliJ's terminal (check the tab says PowerShell; open a new PowerShell tab if not), with the app running, define this helper once. It sends a request and prints the status, every response header and the body:

```powershell
function api($path, $method = 'GET', $headers = @{}) { try { $r = Invoke-WebRequest -UseBasicParsing -Method $method -Uri ('http://127.0.0.1:8085' + $path) -Headers $headers; $c = [int]$r.StatusCode; $h = $r.Headers; $b = $r.Content } catch { $x = $_.Exception.Response; if (-not $x) { return $_.Exception.Message }; $c = [int]$x.StatusCode; $h = $x.Headers; $b = $_.ErrorDetails.Message; if (-not $b) { $b = (New-Object IO.StreamReader($x.GetResponseStream())).ReadToEnd() } }; 'HTTP ' + $c; foreach ($k in $h.Keys) { $k + ': ' + $h[$k] }; $b }
```
The helper lasts only as long as that terminal tab, so paste it again in a new tab.

Your instructor tells you which check to run after each block. (The forging helpers your instructor uses in the live attacks, `tryit`, `forge` and `tamper`, are instructor-only and are not part of this README.) Here is what each one should show.

### After the decoder and filter chain (D2-L02 and D2-L03): no token, bad token

```powershell
api /api/me
api /api/me GET @{ Authorization = 'Bearer not-a-token' }
api /index.html
```
You will know it worked when the first two answer `HTTP 401` with the header `WWW-Authenticate: Bearer` and the same body, code `UNAUTHENTICATED`. The third answers `HTTP 200` and has **no** `Set-Cookie` header: this app never sets a cookie.

> **Looks alarming, is expected: `Responding 401 UNAUTHENTICATED (...)` in the server log.** With no token the class in brackets is `InsufficientAuthenticationException`. With a bad token it is `InvalidBearerTokenException`. The line holds only the exception's type name, never the token. Match the `cid` in the line to the response's `X-Correlation-Id` header to confirm it is yours.

### After login (D2-L05): get a token

Define this helper once. It asks for the password, signs in, prints the failure body if the login fails, and returns the token:

```powershell
function login($handle) { $pw = Read-Host ($handle + ' password'); $body = ConvertTo-Json @{ handle = $handle; password = $pw }; try { (Invoke-RestMethod -Method Post -Uri http://127.0.0.1:8085/api/auth/login -ContentType 'application/json' -Body $body).accessToken } catch { Write-Host (New-Object IO.StreamReader($_.Exception.Response.GetResponseStream())).ReadToEnd() } }
$alice = login demo_alice
if ($alice) { $alice.Split('.').Length }
```
Type the password when it asks (it is a fictional demo password). You will know it worked when the last line prints `3`: a token has three dot-separated parts. If the login fails, the failure body is printed instead and `$alice` stays empty (the lines that use `$alice` below then do not work until a login succeeds).

A token is signed, not secret. To see what is inside, print the middle part:
```powershell
$p = $alice.Split('.')[1].Replace('-', '+').Replace('_', '/'); while ($p.Length % 4) { $p += '=' }; [Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($p))
```
You should see `iss`, `sub` (your user id), `roles`, `handle`, `iat` and `exp`, fifteen minutes apart. Anyone can read these, which is why the token holds no password, email or balance. **Never paste a token into an online decoder.**

Now try a login failure. This prints the failure body:

```powershell
$body = ConvertTo-Json @{ handle = 'demo_alice'; password = 'wrong-password' }
try { Invoke-RestMethod -Method Post -Uri http://127.0.0.1:8085/api/auth/login -ContentType 'application/json' -Body $body } catch { (New-Object IO.StreamReader($_.Exception.Response.GetResponseStream())).ReadToEnd() }
```

You should see code `INVALID_CREDENTIALS`. Change the handle to one that does not exist (`nobody_here`) and run it again: every failure gives the same body text (only the `correlationId` differs), and there is no `WWW-Authenticate` header on these. The browser checks below show the same thing on the sign-in page.

> **Looks alarming, is expected: `Responding 401 INVALID_CREDENTIALS`.** The line is identical for an unknown handle, a wrong password and a locked account, on purpose: the answer must not tell an attacker which handles exist. A lockout shows up only in the audit table (see below). Login takes a noticeable fraction of a second, because BCrypt is slow on purpose.

> **Looks alarming, is expected: `HTTP 501` on `/api/me` with a good token, before D2-L07.** A good token gets through the lock, and the controller then reaches code you have not typed yet. A 501 here means the lock opened for you.

### After the roles and your own data (D2-L07)

With `$alice` from demo_alice (a USER):
```powershell
api /api/me GET @{ Authorization = 'Bearer ' + $alice }
api /api/me/account GET @{ Authorization = 'Bearer ' + $alice }
api /api/users/search?q=de GET @{ Authorization = 'Bearer ' + $alice }
api /api/admin/users GET @{ Authorization = 'Bearer ' + $alice }
api /api/transfers GET @{ Authorization = 'Bearer ' + $alice }
```
You will know it worked when:
- `/api/me` answers `HTTP 200` with your id, handle, first name and role `USER`.
- `/api/me/account` answers `{"balance":"0.00"}` (money travels as text, so it cannot round).
- the search lists handles, first names and a last initial, and **no email**.
- `/api/admin/users` answers `HTTP 403`, code `FORBIDDEN`: you are a USER.
- `/api/transfers` answers `HTTP 404`. Money routes arrive on Day 3. Until then they do not exist, so a USER gets 404 (not 501).

> **Looks alarming, is expected: `RestAccessDeniedHandler : Responding 403 FORBIDDEN` in the server log.** This is the correct denial path: you are signed in but not allowed. It differs from a 401, which means "we do not know who you are".

Repeat with a `demo_admin` token (run `$admin = login demo_admin` and use `$admin` the same way): `/api/admin/users` answers `HTTP 200` with a list of users and **no password or hash field**, and `/api/me/account` answers `HTTP 403`, because an admin has no account.

### In the browser (after D2-L05 and D2-L07)

Open http://127.0.0.1:8085. Try each of these:

1. Sign in as `demo_alice`. You land on **Home** with "Your balance $0.00", a "Find people" search, and no Admin link.
2. Search for `de`: you see handles and a first name with a last initial, no email.
3. Sign out and sign in with a wrong password. You see "Error: Invalid credentials." and nothing about attempts or locks.
4. Sign in as `demo_admin`. You land on **Administration** with a user table.
5. Sign in as `demo_alice` again and open http://127.0.0.1:8085/admin.html by typing it. The page loads (pages hold no secrets) but shows "Error: You don't have permission to do that.", because the server answered 403. Hiding a link protects nothing; the server decides.
6. In the browser's developer tools (F12; a Chromium-based browser such as Chrome or Edge), open Application, Session Storage, and change a character in the token. Reload Home. You land on the sign-in page with "Note: Your session ended. Please sign in again." That note is normal after a token expires or is tampered with.

> **Looks alarming, is expected: red lines in the browser console.** `Failed to load resource: the server responded with a status of 401 ()` for the login call or a bad token, and `... 403 ()` for `admin.html` as a USER. The browser prints every non-2xx answer in red. The page still handles it. A red line that says `Uncaught` is not expected.

### Try the lockout (after D2-L05)

Five wrong passwords in a row lock an account for five minutes. Use **`demo_dave`** so you keep `demo_alice` for the other checks. Try five wrong passwords on the sign-in page, then the correct password: it is refused too, with the same "Invalid credentials." The lock ends by itself after five minutes. A correct login before the lock resets the counter.

### Look at the audit trail in pgAdmin

No database work today, but the audit table now records logins. In a Query Tool on `peerpay_demo`, highlight this and run it with F5:

```sql
SELECT id, action, outcome, reason_code, actor_user_id, actor_handle
FROM peerpay.audit_event ORDER BY id DESC LIMIT 15;
```
You should see `LOGIN_SUCCESS`, `LOGIN_FAILURE` with `BAD_PASSWORD`, `UNKNOWN_HANDLE`, `BAD_HANDLE_FORMAT` or `LOCKED`, and `LOCKOUT`. A failure for a handle that does not exist has an empty `actor_handle`: the text you typed is never stored, because people paste passwords into the handle box.

## Run the tests

In the Maven tool window choose Lifecycle, **test**, or in the terminal:

```powershell
mvn -q test
```
`mvn test` and `mvn package` need no database. The starter ships the tests from Day 1. The solution has the full set.

**Running the tests from IntelliJ instead** (right-click the `src\test\java` folder, **Run 'All Tests'**) also works. Tests whose names end in `IntegrationTest` show as **skipped** (grey), not failed: they belong to your instructor's separate test database. `RepositoryCheck` runs too and uses `peerpay_demo`; it passes when your database and the `peerpay_app` password are right.

> **Many tests fail with `Mockito cannot mock this class` or `Could not modify all classes`?** IntelliJ is running the tests on a JDK newer than 17. Open **File, Project Structure, Project**, set **SDK** to your JDK 17 (Setup step 2), click **OK**, and run the tests again. You do not need to restart IntelliJ.

> **Looks alarming, is expected: a few `ERROR ... Unexpected error` stack traces** in the test runs of both the starter and the solution, and in `mvn -q package`, which runs the tests (an `IllegalStateException` mentioning `com.peerpay.Secret`), plus `WARN ... PageNotFound Request method 'GET' is not supported` lines. Some tests throw on purpose to prove the client gets a generic 500. A newer JDK may also print a Mockito "dynamic agent loading" warning. Both are harmless. The run is good when `mvn test` (without `-q`) ends with `Failures: 0, Errors: 0` and `BUILD SUCCESS`, or `mvn -q test` exits with code 0.

`RepositoryCheck` from Day 1 still exists. It covers the three Day 1 repositories only.

## What "incomplete but not crashing" means

The starter is designed to start and answer even though pieces are missing. A missing code block throws a "not implemented" error, and the app turns that into a clean 501: "This feature isn't built yet." Until D2-L03 is typed, a stand-in filter chain has no token check at all and simply refuses every protected route, so they answer 401 with or without a token. As you finish each `// TODO D2-Lnn`, more of the app starts to work.

## Messages that look alarming but are expected

This is the summary. Each one is also explained at the step where it first appears.

- **`APPLICATION FAILED TO START` with a `PEERPAY_JWT_SECRET` or `PEERPAY_DB_PASSWORD` reason.** A safety check; no secret is printed. Fix `.env` (see "Check your `.env`").
- **`Responding 401 UNAUTHENTICATED (InvalidBearerTokenException)`** (bad token) or **`(InsufficientAuthenticationException)`** (no token). Only the type name is logged.
- **`RestAccessDeniedHandler : Responding 403 FORBIDDEN`.** A signed-in user who is not allowed. The correct path.
- **`Responding 401 INVALID_CREDENTIALS`.** The same line for every kind of login failure, on purpose.
- **A `WWW-Authenticate: Bearer` header** on token 401s only, not on login 401s.
- **`Responding 501 NOT_IMPLEMENTED`, `Responding 4xx ...`** INFO lines in the server log. One line per error answered, no stack trace.
- **Unbuilt routes answer 404, not 501,** on Day 2: for example `/api/transfers` for a USER.
- **"Note: Your session ended. Please sign in again."** Normal after a token expires or is tampered with.
- **Red `Failed to load resource ... 401` or `403`** in the browser console. The browser prints every error status in red.
- **`[cid=none]`**, **`HV000001: Hibernate Validator ...`**, and **`HikariPool-1 - Starting...`** on the first request. As on Day 1.
- **A few deliberate `ERROR ... Unexpected error` stack traces** (and some `WARN ... PageNotFound` lines) in test runs, including `mvn -q package`. The exit code is the check.
- **`[ERROR] Failed to execute goal ... spring-boot-maven-plugin ... exit code: 1`** after a start-up failure, and **`Process terminated with exit code: -1`** after stopping a run in a terminal. Read the `Reason:` line above, not the Maven line.

## Where things live

| Path (in the project folder) | What it is |
|---|---|
| `.env` | Your two secrets. Never committed, never shown on screen |
| `.env.example` | The template you copied to make `.env` |
| `db\` | Database scripts from Day 1 (nothing to run today, except `03` if you lost your passwords) |
| `src\main\java\com\peerpay\security\` | Today's main package: `JwtService`, `JwtConfig`, `SecurityConfig`, `CurrentUser` and the 401 and 403 handlers |
| `src\main\java\com\peerpay\` (others) | `controller`, `service`, `repository`, `dto`, `error`, `config`, `validation` |
| `src\main\resources\application.properties` | Settings (no secrets) |
| `src\main\resources\static\` | Pages, `css\app.css`, `js\` (today you read `auth.js`, `api.js` and `login.js` with your instructor; nothing to type in them) |
| `src\test\` | Tests |

## Setup (first time only)

Skip this if you finished Day 1 Setup on this computer. **First time: about 45 minutes. Ask your instructor for a setup call first. Run all four scripts, `00` to `03`, in order.** Everything here is done by hand, in IntelliJ and in pgAdmin. The **project folder** is the folder that holds `pom.xml`.

**Install first:** IntelliJ IDEA, Maven 3.9, PostgreSQL 18 with pgAdmin 4 (you need the `postgres` superuser password), and a browser. JDK 17 comes through IntelliJ (step 2).

1. **Open the project.** Your instructor gives you a Git address: File, New, Project from Version Control, paste it, pick an empty folder, Clone. Then run `git status` in the terminal (Alt+F12): it should say `nothing to commit, working tree clean`. Click "Trust Project", then "Load Maven Project" if IntelliJ offers it.
2. **Choose JDK 17.** File, Project Structure, Project, SDK: choose a JDK 17, or Add SDK, Download JDK, Version 17, Eclipse Temurin. Then File, Settings, Build, Execution, Deployment, Build Tools, Maven, Runner: set JRE to "Use Project JDK".
3. **Create `.env`.** In the Project view right-click `.env.example`, Copy; right-click the project folder, Paste, and name the copy `.env`. Generate two random values with the command in "Check your `.env`" above (run it twice). Paste one after `PEERPAY_JWT_SECRET=` and the other after `PEERPAY_DB_PASSWORD=`. Save. **Stop screen sharing first**, and never show or commit this file.
4. **Build the database in pgAdmin** (connect to your server as `postgres`):
   1. Right-click **Login/Group Roles**, Create, Login/Group Role. General: Name `peerpay_owner`. Definition: Password (any long value, never needed again). Privileges: **Can login?** ON; **Superuser?**, **Create roles?**, **Create databases?** OFF. Save.
   2. Repeat for `peerpay_app`. Its Password must be **exactly** the value after `PEERPAY_DB_PASSWORD=` in `.env`. If the role already exists, Cancel, then right-click it, Properties, Definition, set the Password again.
   3. Right-click **Databases**, Create, Database: Database `peerpay_demo`, Owner `peerpay_owner`. Save.
   4. Right-click `peerpay_demo`, **Query Tool**. File, Open File: `db\00-database-setup.sql`, press F5. Then do the same for `db\01-schema.sql`, `db\02-grants.sql` and `db\03-seed.sql`, each as a whole file, in that order. Leave auto-commit ON. Do not edit them.
   5. After `03`, open the **Messages** tab and write down the demo passwords (see "Your demo users"). Optional but useful: `db\04-what-the-app-cannot-do.sql` shows what the app role cannot do; run it one statement at a time after `SET ROLE peerpay_app;` and finish with `RESET ROLE;`.

   If a script stops with an error, it changed nothing: fix the cause and run the same file again. `You are connected to database "postgres". Right-click peerpay_demo in pgAdmin and open the Query Tool from there.` means you opened the Query Tool on the wrong database. `schema "peerpay" already exists` means `01` ran twice: to start over, right-click `peerpay_demo`, choose **Delete (Force)**, create it again (step 4.3) and run `00` to `03` again.

Questions? Ask your instructor. The security ideas in this course are always "what could go wrong, and what stops it?"
