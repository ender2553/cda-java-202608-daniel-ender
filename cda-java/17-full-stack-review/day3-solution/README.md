# PeerPay, Day 3: sign in from the browser, then money, safe retries and hardening

PeerPay is a small, fictional peer-to-peer payments app. It uses no real money and no real people. You build it over three days to learn how to write secure code at every layer: database, back end, and browser. Day 1 made registration safe and Day 2 built the lock on the door on the server. Today you connect the browser to that lock: you write the JavaScript that signs a user in, keeps the token and sends it with every call. Then your instructor walks you through the code that moves money, which is already finished, and the questions are: what if the same button is pressed twice, what if two requests arrive at the same moment, and what if text from one user is shown to another?

**One project folder for all three days.** It is the same folder you opened on Day 1. Each day's starter and solution arrives as a git tag in it (see "Taking a later snapshot, or catching up" below). Your `.env` file stays. Why one folder with tags: your `.env` and IntelliJ settings stay put, and each day starts from a known-good copy instead of everyone's half-finished code.

**New today: the project folder has two parts.** `app` is the Java (Spring Boot) project: `pom.xml`, the code, the tests and the database scripts. `view` is everything the browser loads: the four pages, `css\app.css` and `js\`, plus `view\test`, the JavaScript tests, which run in any editor (see "Run the tests"). You run the app from IntelliJ and the pages from VS Code (Live Server). The app also reads the pages straight from `view`, so http://127.0.0.1:8085 shows the same pages as on Day 2. Your `.env` does not move: it stays in the project folder, next to `app` and `view`.

**Which snapshot am I in?**
- **Starter** (`day3-starter`, what you get before class): three blocks of browser code are missing, marked `// TODO D3-L01`, `D3-L02` and `D3-L03`, all in `view\js`. Your instructor writes them live on the shared screen and you type along from the screen. Everything else is finished: the whole back end (adding money, sending, requests, freeze, the audit log, the security headers) works from the start, and you can try all of it from PowerShell. Until you finish the three blocks, the browser cannot sign you in: the Sign in button says `Error: This feature isn't built yet.`, and Home sends you back to the sign-in page.
- **Solution** (`day3-solution`, released after class): the finished code. If you are reading this in the solution, the code is complete: read it, run it, and compare it with your own work. Comments that start with `// LIVE` (followed by BEGIN, END or STUB) mark the blocks typed live in class; ignore them.

**Names in code comments.** FR = functional requirement, NFR = non-functional requirement, T = threat number in the project's threat table (for example `T29`; the full table is in "The threats behind the T numbers" near the end of this page). References like "Architecture 1.2" or "UI-Spec 4.0" point to the course design documents; you do not need them.

**Errors are normal.** Red text, a failed step or a typo on the first try is part of the day, not a sign you did something wrong. Read the first `ERROR` line, check the list "Messages that look alarming but are expected" below, and then ask.

## What Day 3 covers

**You type (three blocks):**
- `view\js\auth.js` (D3-L01): where the browser keeps the token (`sessionStorage`), and why reading the handle and role out of it is for display only.
- `view\js\login.js` (D3-L02): the Sign in button calls `POST /api/auth/login`, keeps the token, and opens the right page. Every failed sign-in shows the same sentence.
- `view\js\api.js` (D3-L03): every later call carries the token in a header, and a 401 means "your session ended".

**Your instructor walks you through (already in your starter; you read along and try it):**
- Adding money from a pretend bank, and sending money to another user, each in one database transaction.
- Row locks, so two requests at the same moment cannot spend the same dollars.
- Idempotency: the same payment sent twice (a double-click, a retry) moves money once.
- Money requests: ask, accept, decline, cancel.
- Freezing a user, and an audit row for every successful and every refused money move (bad input, replays and permission denials are not audited).
- Browser hardening: a strict Content-Security-Policy, memos shown only as text, and a Send button that cannot be pressed twice.
- Live attacks: your instructor tries to break the finished app on the shared screen.

**There is no database work today.** Every table, column, constraint and grant already exists from Day 1. Your database, your demo passwords and your `.env` are used as they are. Every account is at **$0.00**, so your first step is to add money.

## After class

1. Take `day3-solution` (the steps are in "Taking a later snapshot, or catching up").
2. Compare it with your own copy: read the finished version of the three blocks you typed (or only watched), and read the money code from the walkthrough again at your own pace.
3. Keep all the solution tags (`day1-solution`, `day2-solution`, `day3-solution`). They are your reference for the whole course.
4. Pick one stretch idea, if you want one: a refund flow with its own idempotency key; a per-user rate limit on top-ups; HSTS, once the app sits behind HTTPS; or reading the integration tests in `app\src\test` (your instructor runs them; they need their own database).

## Start here

1. **Did you finish Day 1 Setup on this computer?** Then take `day3-starter` before class (see "Taking a later snapshot, or catching up" below). Your `.env` already holds both values, and the roles and database exist.
2. **Strongly recommended before class:** with the starter taken, run `mvn -q test -Dtest=RepositoryCheck` in IntelliJ's terminal, from the `app` folder (type `cd app` first if the prompt does not end in `\app`). It exits 0 (no red `BUILD FAILURE`) when your database and the `peerpay_app` password are right. A failure here is much easier to fix today than in class.
3. **New to the course, or on a new computer?** Do the "Setup (first time only)" section at the bottom of this page first (about 45 minutes: ask your instructor for a setup call first), then come back here.

## Check your `.env` (30 seconds)

Day 3 adds **no new secrets**. Open `.env` (in the project folder, next to the `app` and `view` folders) **after you stop screen sharing**. It must still hold two lines, each with a real value after the `=`:

- `PEERPAY_DB_PASSWORD=` the password of the `peerpay_app` role.
- `PEERPAY_JWT_SECRET=` the key that signs your tokens.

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

Each day's starter and solution is a **tag**: a named snapshot of the whole project, kept in the shared git repository. The tags are `day1-starter`, `day1-solution`, `day2-starter`, `day2-solution`, `day3-starter` and `day3-solution`. `git fetch --tags` downloads the list of tags. `git reset --hard <tag-name>` makes your folder match one of them.

**Today you take `day3-starter` before class, when your instructor says it is ready.** It already contains the finished Day 1 and Day 2 code, so you lose nothing you need. Your own typed Day 2 code is replaced by the instructor's Day 2 solution.

**During class there is no catch-up step.** If you fall behind, keep following the shared screen and watch. After class take `day3-solution` to see the finished code.

In IntelliJ's terminal (Alt+F12), opened in the project folder, the top folder you cloned (the path in the prompt shows it; if it ends in `\app`, type `cd ..` first), type these two lines. They are plain text on purpose, because the second one throws away your local changes:

```text
git fetch --tags
git reset --hard <tag-name>
```

Replace `<tag-name>` with the tag you were told, for example `day3-starter` now or `day3-solution` after class. Then, in the Maven tool window (right edge, the `m` icon), click Reload All Maven Projects.

**The first time you take a Day 3 tag, tell IntelliJ where `pom.xml` went.** Day 3 moves it into the `app` folder. In the Project view, right-click `app\pom.xml` and choose **Add as Maven Project** (if IntelliJ offers a "Load Maven Project" pop-up, click that instead). You will know it worked when the Maven tool window lists `peerpay` with its Lifecycle and Plugins again. If it also shows an older entry with a red error about a missing `pom.xml`, right-click that entry and choose **Unlink Maven Projects**. Later, taking a Day 1 or Day 2 tag moves `pom.xml` back to the top: right-click that `pom.xml` and Add as Maven Project again.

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

**Lost the passwords?** In pgAdmin, right-click `peerpay_demo`, choose Query Tool, open `app\db\03-seed.sql` (File, Open File) and run the whole file with F5. Read the new passwords in the **Messages** tab and write them down. The old ones stop working and nobody's balance changes.

**Every account starts at $0.00.** Nobody can send anything until they add money, so the first thing you do is add money from "Demo Bank (simulated)". One top-up is between $1.00 and $1,000.00, and you may add at most $2,000.00 in any 24 hours. Sending and requesting are between $0.01 and $5,000.00. An admin has no account and cannot move money.

## Build and run

Use the Maven tool window. Lifecycle, double-click **package** to build. Plugins, spring-boot, double-click **spring-boot:run** to run (stop it with the red square in the Run window; stopping a run in a terminal with Ctrl+C can print `Process terminated with exit code: -1`, which is expected). Or use `mvn` in IntelliJ's terminal, from the `app` folder (if the prompt does not end in `\app`, type `cd app` first):

```powershell
mvn -q package
mvn -q spring-boot:run
```

A terminal's `mvn` uses the Java that your computer's `JAVA_HOME` names, which may be newer than 17, and on a newer JDK the tests fail with Mockito errors (a run on JDK 26, for example, prints tens of thousands of lines). Run `mvn -v` once. If it does not say `Java version: 17.x`, either run this once in that terminal tab (put the JDK 17 folder shown in File, Project Structure, SDKs between the quotes), or use the Maven tool window, which uses the project JDK when Runner JRE is "Use Project JDK" (Setup step 2):
```text
$env:JAVA_HOME = '<JDK 17 folder>'
```

You will know it worked when the log says `Started PeerPayApplication in ... seconds`. Open http://127.0.0.1:8085. After you change a `.java` file in `app`, stop and run it again.

**Pages from VS Code Live Server (today's typing).** Keep the app running. In VS Code (with the Live Server extension installed), choose File, Open Folder, and pick the `view` folder itself. Click **Go Live** in the status bar: the pages open at http://127.0.0.1:5500. The file `view\.vscode\settings.json` passes every `/api/...` call through to the app on 8085, so nothing else needs setting up. When you save a file in `view`, Live Server reloads the page: no restart. The address 8085 still works too: the app reads `view` directly, so it shows your saved changes after a reload. It is also the only address that sends the security headers (Content-Security-Policy): use 8085 for "Try it: the browser's rulebook". Each address keeps its own sign-in.

> **Looks alarming, is expected: start-up lines and silence.** The log is a stream of `INFO [cid=none] ...` lines (`cid` is the correlation id: a short code the server gives each request so its log lines can be matched to it. It exists only during a request). There is no `Using generated security password` line, because we define our own security rules. `mvn -q` means quiet, but `mvn -q package` still runs the tests, so expect a few hundred lines: `INFO` lines, a `HV000001: Hibernate Validator` version line, some `WARN ... PageNotFound Request method 'GET' is not supported` lines, and a few deliberate `ERROR ... Unexpected error` stack traces (an `IllegalStateException` mentioning `com.peerpay.Secret`) from tests that throw on purpose. The check is the exit code: `$LASTEXITCODE` in PowerShell should print `0`. You will see `HikariPool-1 - Starting...` on your first request that needs the database, not at start-up.

> **Looks alarming, is expected: a 500 on your first login with `password authentication failed for user "peerpay_app"` in the log.** The database password in `.env` does not match the password of the `peerpay_app` role in pgAdmin. The log shows a long stack trace and one `Responding 500 INTERNAL_ERROR` line. Fix: in pgAdmin right-click the role, Properties, Definition, set the Password to the `.env` value, Save, restart the app.

If you changed the Maven JDK, remember it must be JDK 17 (Setup step 2).

## Checking your work

You can check with the browser, and with a few PowerShell lines. In IntelliJ's terminal (check the tab says PowerShell; open a new PowerShell tab if not), with the app running, define these two helpers once. `api` sends a request and prints the status, every response header and the body. It is the Day 2 helper with one new optional fourth part, the JSON body. `login` asks for a demo password, signs in and returns the token:

```powershell
function api($path, $method = 'GET', $headers = @{}, $body = $null) { try { $a = @{ UseBasicParsing = $true; Method = $method; Uri = ('http://127.0.0.1:8085' + $path); Headers = $headers }; if ($body) { $a.ContentType = 'application/json'; $a.Body = $body }; $r = Invoke-WebRequest @a; $c = [int]$r.StatusCode; $h = $r.Headers; $b = $r.Content } catch { $x = $_.Exception.Response; if (-not $x) { return $_.Exception.Message }; $c = [int]$x.StatusCode; $h = $x.Headers; $b = $_.ErrorDetails.Message; if (-not $b) { $b = (New-Object IO.StreamReader($x.GetResponseStream())).ReadToEnd() } }; 'HTTP ' + $c; foreach ($k in $h.Keys) { $k + ': ' + $h[$k] }; $b }
function login($handle) { $pw = Read-Host ($handle + ' password'); $body = ConvertTo-Json @{ handle = $handle; password = $pw }; try { (Invoke-RestMethod -Method Post -Uri http://127.0.0.1:8085/api/auth/login -ContentType 'application/json' -Body $body).accessToken } catch { Write-Host (New-Object IO.StreamReader($_.Exception.Response.GetResponseStream())).ReadToEnd() } }
```
The helpers last only as long as that terminal tab, so paste them again in a new tab. Money moves as text such as `"25.00"`, never as a floating-point number.

Sign in as three users (type each password when it asks; they are fictional demo passwords). A token lasts 15 minutes: if a call answers `HTTP 401` later, run `login` again.

```powershell
$alice = login demo_alice
$bob = login demo_bob
$admin = login demo_admin
```

The PowerShell checks work from the start: the back end is complete in your starter. Only the browser needs the three blocks you type. (The race demo and the other live attacks are instructor-only and are not part of this README.)

### Sign in from the browser (D3-L01 to D3-L03)

Use Live Server (http://127.0.0.1:5500, see "Build and run"). After each block, save the file: Live Server reloads the page. Open developer tools with F12 (a Chromium-based browser such as Chrome or Edge). You use three of its tabs: **Console**, **Network** and **Application**.

**Before you start (the starter).** Open http://127.0.0.1:5500 and sign in as `demo_alice`: you see `Error: This feature isn't built yet.`. Type http://127.0.0.1:5500/app.html in the address bar: you are sent straight back to the sign-in page, because the browser has no token.

> **Looks alarming, is expected: a red `Failed to load resource ... 404` for `/favicon.ico` on the first page load,** and a server log line `Request rejected by the framework: 404 (NoResourceFoundException)`. The browser asks for a tab icon the app does not have. Harmless.

**After D3-L01 (`auth.js`).** Sign in still says "This feature isn't built yet." (that is D3-L02), so put a token in by hand. On http://127.0.0.1:5500, in the Console, type this line. Its middle part is `{"handle":"demo_alice","roles":["USER"]}` in Base64; nobody signed it:

```text
sessionStorage.setItem('peerpay.token', 'x.eyJoYW5kbGUiOiJkZW1vX2FsaWNlIiwicm9sZXMiOlsiVVNFUiJdfQ.x')
```
Then open http://127.0.0.1:5500/app.html. You will know it worked when Home loads with `@demo_alice` in the nav bar and no Admin link, while every card says `Authentication is required.` (expected; the note below explains why): the page believed the token, and the server refused every call. In Application, Session Storage, `http://127.0.0.1:8085`, you see the key `peerpay.token`. Press **Sign out**: you are back on the sign-in page and the key is gone. (If Chrome refuses a pasted line in the Console and asks you to type `allow pasting`, that is a browser safety feature: type the line yourself, or type `allow pasting` once.)

> **Looks alarming, is expected (until D3-L03): red `Failed to load resource: the server responded with a status of 401 ()` lines in the browser console,** one per call the page makes, and `Responding 401 UNAUTHENTICATED (InsufficientAuthenticationException)` lines in the server log. Nothing sends the token yet, so the server refuses every protected call, as it should. A red line that says `Uncaught` is different: it means a typo in your block (the message names the file and line).

**After D3-L02 (`login.js`).** Open the Network tab, then sign in as `demo_alice` with her password. You will know it worked when:
- you land on **Home** with `@demo_alice` in the nav bar, and every card says `Authentication is required.` **That is expected:** nothing sends the token yet;
- in Network, the `account` request answered `401`, and its request headers have **no** `Authorization` line;
- in Application, Session Storage, `peerpay.token` holds a real token (it starts with `eyJ`).

Sign out and sign in with a wrong password (once): `Error: Invalid credentials.` appears under the form, the password box is emptied and the handle stays. The same sentence appears for a handle that does not exist, so nobody can learn which handles are real. Do not try more than one or two wrong passwords: five in a row lock the account for five minutes.

> **Looks alarming, is expected: `Responding 401 INVALID_CREDENTIALS`** in the server log after a wrong password. One INFO line, no stack trace, and never the handle or password you typed.

**After D3-L03 (`api.js`).** Save the file (Live Server reloads the page). Sign in as `demo_alice` (your last check ended signed out). You will know it worked when:
- Home loads: "Your balance" `$0.00`, Activity "No activity yet";
- in Network, the `account` request's headers include `Authorization: Bearer eyJ...` (your own token in your own developer tools is fine; never paste it into chat or a screenshot);
- **Find people** with `demo` lists handles with a first name and last initial;
- typing http://127.0.0.1:5500/admin.html as `demo_alice` shows "Error: You don't have permission to do that.": the server answered 403;
- signing in as `demo_admin` opens **Administration** with the Users table.

Now end a session on purpose. Tick **Preserve log** in the Network tab first, so the 401 stays visible after the page changes:
1. As `demo_alice` on Home, in Application, Session Storage, double-click the value of `peerpay.token`, change one character in the middle of the last part (after the second dot, not the final character), press Enter, and reload. You are sent to the sign-in page with "Note: Your session ended. Please sign in again.", and the key is gone.
2. Sign in again, delete the `peerpay.token` key entirely, and reload Home. You are sent to the sign-in page **without** the note: no token at all is a first-time visitor, not an ended session.
3. Sign in with a wrong password: `Error: Invalid credentials.`, and you stay on the form. A wrong password is also a 401, but it is not an ended session.

The same thing happens on its own after 15 minutes, when the token expires.

> **Looks alarming, is expected: red `401 ()` lines just before the page changes (one or several),** and `Responding 401 UNAUTHENTICATED (InvalidBearerTokenException)` in the server log. The server refused a token it could not verify, and the page handled it.

### Try it: add money, and a repeat pays once

Run the "Try it" checks in the order they appear. Each one starts from the balance the one before it left. If your totals differ because you skipped or repeated a step, compare the change (`-$20.00`), not the total. They work in the starter and in the solution.

Every send, top-up and accept carries an `Idempotency-Key`: a fresh random id (a GUID) that names one intent. This adds $100.00 twice with the **same** key:

```powershell
$k = [string][guid]::NewGuid()
$h = @{ Authorization = 'Bearer ' + $alice; 'Idempotency-Key' = $k }
api /api/topups POST $h (ConvertTo-Json @{ amount = '100.00' })
api /api/topups POST $h (ConvertTo-Json @{ amount = '100.00' })
api /api/me/account GET @{ Authorization = 'Bearer ' + $alice }
```
You will know it worked when the first call answers `HTTP 201` with `"type":"TOPUP"`, `"direction":"IN"`, `"sourceLabel":"Demo Bank (simulated)"` and `"amount":"100.00"`. The second answers `HTTP 200` with the header `Idempotent-Replay: true` and the same body (same `id`): the original result, no new money. The balance is `{"balance":"100.00"}`: it was added **once**.

Now try to break the rules:

```powershell
api /api/topups POST $h (ConvertTo-Json @{ amount = '50.00' })
api /api/topups POST @{ Authorization = 'Bearer ' + $alice; 'Idempotency-Key' = [string][guid]::NewGuid() } (ConvertTo-Json @{ amount = '0.50' })
api /api/topups POST @{ Authorization = 'Bearer ' + $alice; 'Idempotency-Key' = [string][guid]::NewGuid() } (ConvertTo-Json @{ amount = '10.00'; balance = '999999.00' })
api /api/topups POST @{ Authorization = 'Bearer ' + $alice } (ConvertTo-Json @{ amount = '10.00' })
```
- The first answers `HTTP 409`, code `IDEMPOTENCY_KEY_REUSED`: the same key with a different amount is refused, and nothing changes.
- The second answers `HTTP 400`, code `VALIDATION_FAILED`: a top-up is at least $1.00.
- The third answers `HTTP 201` for $10.00. The `balance` you sent was **ignored**: no such field exists, and your balance is now $110.00.
- The fourth (no `Idempotency-Key` header) answers `HTTP 400`.

> **Looks alarming, is expected: `Responding 400 VALIDATION_FAILED`, `Responding 409 IDEMPOTENCY_KEY_REUSED` and `Request rejected by the framework: 400 (MissingRequestHeaderException)` in the server log.** One INFO line per refused request, no stack trace, with a `cid` that matches the `X-Correlation-Id` header. An `Idempotent-Replay: true` header on a `200` is the feature working, not an error. The missing-key `400` has the detail `The request could not be read.` and the code `VALIDATION_FAILED`.

The code behind this is `IdempotencyService.claim` (in `app\src\main\java\com\peerpay\service`): the key is claimed as the very first database action, in the same transaction as the money.

### Try it: ask, then accept

Do the check above first (alice needs a balance). Accepting a request runs the same locked money move as a send (`TransferWorker.moveMoney`): lock both accounts, then check the balance and the frozen flags.

```powershell
api /api/requests POST @{ Authorization = 'Bearer ' + $bob } (ConvertTo-Json @{ payerHandle = 'demo_alice'; amount = '20.00'; memo = 'Lunch' })
$page = Invoke-RestMethod -Uri 'http://127.0.0.1:8085/api/requests?box=incoming' -Headers @{ Authorization = 'Bearer ' + $alice }
$rid = $page.items[0].id
$ka = [string][guid]::NewGuid()
$ha = @{ Authorization = 'Bearer ' + $alice; 'Idempotency-Key' = $ka }
api "/api/requests/$rid/accept" POST $ha
api "/api/requests/$rid/accept" POST $ha
api "/api/requests/$rid/accept" POST @{ Authorization = 'Bearer ' + $alice; 'Idempotency-Key' = [string][guid]::NewGuid() }
api /api/me/account GET @{ Authorization = 'Bearer ' + $alice }
```
You will know it worked when:
- the request is created with `HTTP 201`, status `PENDING`, direction `OUTGOING` (that is bob's view);
- the first accept answers `HTTP 201` with `"type":"TRANSFER"`, `"direction":"OUT"`, `"counterpartyHandle":"demo_bob"`, `"amount":"20.00"` and the memo `Lunch`;
- the second accept (same key) answers `HTTP 200` with `Idempotent-Replay: true`;
- the third accept (new key) answers `HTTP 409`, code `REQUEST_NOT_PENDING`: that request is already answered;
- alice's balance is `"90.00"` ($110.00 minus $20.00), once.

Only the **named payer** can accept. Anyone else, including the requester, gets `HTTP 404` (not 403, because 403 would confirm the request exists). Try it as bob on the same id:

```powershell
api "/api/requests/$rid/accept" POST @{ Authorization = 'Bearer ' + $bob; 'Idempotency-Key' = [string][guid]::NewGuid() }
```

### Try it: the rules around a payment

With `$alice` ($90.00) sending to `demo_bob`:

```powershell
$ks = [string][guid]::NewGuid()
$hs = @{ Authorization = 'Bearer ' + $alice; 'Idempotency-Key' = $ks }
api /api/transfers POST $hs (ConvertTo-Json @{ recipientHandle = 'demo_bob'; amount = '25.00'; memo = 'Thanks' })
api /api/transfers POST $hs (ConvertTo-Json @{ recipientHandle = 'demo_bob'; amount = '25.00'; memo = 'Thanks' })
api /api/transfers POST $hs (ConvertTo-Json @{ recipientHandle = 'demo_bob'; amount = '30.00'; memo = 'Thanks' })
api /api/transfers POST @{ Authorization = 'Bearer ' + $alice; 'Idempotency-Key' = [string][guid]::NewGuid() } (ConvertTo-Json @{ recipientHandle = 'demo_alice'; amount = '1.00' })
api /api/transfers POST @{ Authorization = 'Bearer ' + $alice; 'Idempotency-Key' = [string][guid]::NewGuid() } (ConvertTo-Json @{ recipientHandle = 'nobody_here'; amount = '1.00' })
api /api/me/account GET @{ Authorization = 'Bearer ' + $alice }
```
You will know it worked when:
- the first answers `HTTP 201`, direction `OUT`, amount `"25.00"`;
- the second (same key, same body) answers `HTTP 200` with `Idempotent-Replay: true`;
- the third (same key, different amount) answers `HTTP 409`, code `IDEMPOTENCY_KEY_REUSED`;
- sending to yourself answers `HTTP 422`, code `SELF_TRANSFER`;
- an unknown handle answers `HTTP 404`, code `NOT_FOUND`;
- alice's balance is `"65.00"`: the $25.00 left once.

Now a payment that cannot succeed, and then a retry of the **same** key once it can:

```powershell
$kf = [string][guid]::NewGuid()
$hf = @{ Authorization = 'Bearer ' + $alice; 'Idempotency-Key' = $kf }
api /api/transfers POST $hf (ConvertTo-Json @{ recipientHandle = 'demo_bob'; amount = '500.00' })
api /api/topups POST @{ Authorization = 'Bearer ' + $alice; 'Idempotency-Key' = [string][guid]::NewGuid() } (ConvertTo-Json @{ amount = '1000.00' })
api /api/transfers POST $hf (ConvertTo-Json @{ recipientHandle = 'demo_bob'; amount = '500.00' })
```
The first answers `HTTP 422`, code `INSUFFICIENT_FUNDS`. The top-up adds $1,000.00. The third, with the same key as the first, answers `HTTP 201`: **a failed attempt does not burn its key**, because the claim rolls back with everything else.

> **Looks alarming, is expected: `Responding 422 INSUFFICIENT_FUNDS`, `422 SELF_TRANSFER`, `404 NOT_FOUND` and similar INFO lines.** Each business rule that refuses a request writes one INFO line, never a stack trace. At the default log level the server prints no line about the rollback itself, and none about the audit row.

### Try it: failures leave a trace

A failed payment rolls back, including anything it wrote. `TransferService.audited` writes the failure row **after** the rollback. Send a payment that is refused (`5000.00` is more than your balance, so it answers `HTTP 422`), then, as the admin, read the audit log (the filter works on `action` and `actor` only; unknown parameters are ignored):

```powershell
api /api/transfers POST @{ Authorization = 'Bearer ' + $alice; 'Idempotency-Key' = [string][guid]::NewGuid() } (ConvertTo-Json @{ recipientHandle = 'demo_bob'; amount = '5000.00' })
api "/api/admin/audit?action=TRANSFER&actor=demo_alice" GET @{ Authorization = 'Bearer ' + $admin }
```
You should see rows with `"outcome":"SUCCESS"` for the sends and a row with `"outcome":"FAILURE"` and `"reasonCode":"INSUFFICIENT_FUNDS"` for each refused one (the earlier refusals, such as `SELF_TRANSFER` and `IDEMPOTENCY_KEY_REUSED`, have FAILURE rows too). The row holds only a short reason code: never the memo, the amount text or the request body. In pgAdmin you can read the same rows:

```sql
SELECT id, action, outcome, reason_code, actor_handle, target_type, target_id
FROM peerpay.audit_event ORDER BY id DESC LIMIT 15;
```

### Try it: an admin stops one user

If a call answers `HTTP 401`, a token has expired: run `$bob = login demo_bob` (or the same for `$alice`, `$admin`) again.

```powershell
$bobId = (Invoke-RestMethod -Uri http://127.0.0.1:8085/api/me -Headers @{ Authorization = 'Bearer ' + $bob }).id
$adminId = (Invoke-RestMethod -Uri http://127.0.0.1:8085/api/me -Headers @{ Authorization = 'Bearer ' + $admin }).id
api "/api/admin/users/$bobId/freeze" POST @{ Authorization = 'Bearer ' + $admin }
api /api/transfers POST @{ Authorization = 'Bearer ' + $alice; 'Idempotency-Key' = [string][guid]::NewGuid() } (ConvertTo-Json @{ recipientHandle = 'demo_bob'; amount = '1.00' })
api /api/transfers POST @{ Authorization = 'Bearer ' + $bob; 'Idempotency-Key' = [string][guid]::NewGuid() } (ConvertTo-Json @{ recipientHandle = 'demo_alice'; amount = '1.00' })
api /api/me/account GET @{ Authorization = 'Bearer ' + $bob }
api "/api/admin/users/$adminId/freeze" POST @{ Authorization = 'Bearer ' + $admin }
api "/api/admin/users/$bobId/freeze" POST @{ Authorization = 'Bearer ' + $alice }
api "/api/admin/users/$bobId/unfreeze" POST @{ Authorization = 'Bearer ' + $admin }
```
You will know it worked when:
- the freeze answers `HTTP 204` (no body);
- alice sending to the frozen bob answers `HTTP 422`, code `RECIPIENT_FROZEN`;
- frozen bob sending answers `HTTP 403`, code `ACCOUNT_FROZEN`, but bob can still **read**: his balance answers `HTTP 200`. His old token still works, because this app does not revoke tokens: a stateless JWT stays valid until it expires (15 minutes); a denylist or server-side sessions would change that, at a cost; the money endpoints read the frozen flag from the database, which is why he still cannot move money;
- freezing the admin answers `HTTP 422`, code `TARGET_NOT_FREEZABLE` (an admin can never be frozen);
- a USER trying to freeze anyone answers `HTTP 403`, code `FORBIDDEN`;
- the unfreeze answers `HTTP 204`.

A frozen user can still decline and cancel requests; only moving money is blocked.

> **Looks alarming, is expected: `Responding 403 ACCOUNT_FROZEN` and `Responding 422 RECIPIENT_FROZEN`** in the server log, each with a matching FAILURE audit row. `TARGET_NOT_FREEZABLE` and `FORBIDDEN` write an INFO line but no audit row.

### Try it: the browser's rulebook

```powershell
api /index.html
api /api/me GET @{ Authorization = 'Bearer ' + $alice }
```
You will know it worked when both answers include `Content-Security-Policy: default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; object-src 'none'; base-uri 'none'; form-action 'self'; frame-ancestors 'none'` and `Referrer-Policy: no-referrer`, next to the headers Spring already sends (`X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, and a `Cache-Control` that says `no-store`). They are set in `SecurityConfig.securityHeaders`, and they are on from the start. There is no `Strict-Transport-Security` header: the app serves plain HTTP on this computer only. (`api /index.html` prints the page's HTML after the headers: that is expected, read the headers at the top.)

### Try it: text, never markup

Send a memo that looks like HTML (bob must be unfrozen):

```powershell
api /api/transfers POST @{ Authorization = 'Bearer ' + $alice; 'Idempotency-Key' = [string][guid]::NewGuid() } (ConvertTo-Json @{ recipientHandle = 'demo_bob'; amount = '1.00'; memo = '<img src=x onerror=alert(1)>' })
```
Then open http://127.0.0.1:5500, sign in as `demo_bob` (this needs your three blocks) and look at **Activity**. You will know it worked when the memo appears as the literal text `<img src=x onerror=alert(1)>`, there is no alert box, and developer tools (F12) Elements show a plain `<p>` with that text and **no** `<img>` element. The code that does this is `memoBlock` in `view\js\feed.js`: it puts the memo in with `textContent`. Memos over 80 characters get a "Show full memo" button.

The memo limits, if you want to try them: 280 characters, and the NUL character is the only character refused. The limit counts the way Java counts, in UTF-16 units, so a memo of 141 emoji is refused. That is a documented limit.

```powershell
api /api/transfers POST @{ Authorization = 'Bearer ' + $alice; 'Idempotency-Key' = [string][guid]::NewGuid() } (ConvertTo-Json @{ recipientHandle = 'demo_bob'; amount = '1.00'; memo = ('x' * 281) })
```
This answers `HTTP 400`, code `VALIDATION_FAILED`, with "Use at most 280 characters." under `memo`.

### Try it: in the browser

This needs your three sign-in blocks (or the solution). Open http://127.0.0.1:5500. Try each of these:

1. Sign in as `demo_alice`. Home shows your balance, **Find people**, **Send money**, **Request money**, **Add money**, **Requests** and **Activity**. There is no Admin link.
2. Add money: enter `25.00`. You see `Success: Added $25.00 from Demo Bank (simulated).` and a **Simulated** badge on the Activity row. Your balance goes up by $25.00.
3. Send money: To `demo_bob`, Amount `5.00`, a short memo. The button reads `Sending...` and is disabled while the call runs. You see `Success: You sent $5.00 to @demo_bob.` and the balance and Activity update from the server.
4. Send $5,000.00 (more than you have). You see "Error: You don't have enough balance for this payment." and nothing changes.
5. Request money: ask `demo_bob` for `10.00`. Sign in as `demo_bob` in another browser window (or a private window; if his balance is $0.00, add money as bob first), open **Requests** and press **Accept**. The balance moves. Try **Decline** on one request and **Cancel** on another.
6. Sign in as `demo_admin`: Administration has **Users** (a Freeze button with a "Confirm freeze" step; admins show "Can't be frozen") and an **Audit log** you can filter by action and actor handle.
7. Freeze `demo_bob` as the admin, then sign in as `demo_bob`: a banner says `Warning: Your account is frozen. You can still look at your balance and activity, but you can't send, request, accept, or add money. Please contact an administrator.` and the Send, Request and Add money buttons are off. The explanation is only a convenience: the server is the real control. Unfreeze him again.

> **Looks alarming, is expected: red lines in the browser console.** `Failed to load resource: the server responded with a status of 422 ()` for a refused send or top-up, `403 ()` for a frozen user, `400 ()` for a bad audit filter, and `403 ()` on `/api/admin/*` if a USER opens `admin.html`. The browser prints every non-2xx answer in red, and the line names the call. The page still handles it. You will also see `Failed to load resource ... 404` for `/favicon.ico` on the first page load, and a server log line `Request rejected by the framework: 404 (NoResourceFoundException)`: the browser asks for a tab icon we do not have. Harmless. A red line that says `Uncaught` is different: tell your instructor.

> **Looks alarming, is expected: a blocked inline script when your instructor demonstrates the security policy.** `Executing inline script violates the following Content Security Policy directive 'script-src 'self''. ... The action has been blocked.` (and the same for an inline event handler) is the control working: the browser refuses code that did not come from our own files.

### Try the limits

Add up to $2,000.00 in 24 hours with `demo_dave` (a different user, so you keep alice's balance), then one more dollar:

```powershell
$dave = login demo_dave
api /api/topups POST @{ Authorization = 'Bearer ' + $dave; 'Idempotency-Key' = [string][guid]::NewGuid() } (ConvertTo-Json @{ amount = '1000.00' })
api /api/topups POST @{ Authorization = 'Bearer ' + $dave; 'Idempotency-Key' = [string][guid]::NewGuid() } (ConvertTo-Json @{ amount = '1000.00' })
api /api/topups POST @{ Authorization = 'Bearer ' + $dave; 'Idempotency-Key' = [string][guid]::NewGuid() } (ConvertTo-Json @{ amount = '1.00' })
```
The first two answer `HTTP 201`; the third answers `HTTP 422`, code `TOPUP_LIMIT_EXCEEDED`. The window is rolling: each top-up stops counting 24 hours after it was made.

## Run the tests

In the Maven tool window choose Lifecycle, **test**, or in the terminal, from the `app` folder:

```powershell
mvn -q test
```
`mvn test` and `mvn package` need no second database. The back end is finished in the starter, so the starter already has every Java test, and they all pass.

> **Looks alarming, is expected: a few `ERROR ... Unexpected error` stack traces** in the test runs of both the starter and the solution, and in `mvn -q package`, which runs the tests (an `IllegalStateException` mentioning `com.peerpay.Secret`), plus `WARN ... PageNotFound Request method 'GET' is not supported` lines. Some tests throw on purpose to prove the client gets a generic 500. You may also see `OpenJDK 64-Bit Server VM warning: Sharing is only supported for boot loader classes because bootstrap classpath has been appended`, a JVM notice at test start-up. The exit code is the check. A newer JDK may also print a Mockito "dynamic agent loading" warning, or fail the tests with Mockito errors: use JDK 17 (Setup step 2).

> **Looks alarming, is expected: integration tests show as skipped.** In IntelliJ, test classes named `*IntegrationTest` are shown as skipped or not run. They need their own database, so the normal build leaves them out. Your instructor runs them separately.

`RepositoryCheck` from Day 1 still exists. It covers the three Day 1 repositories only.

### The JavaScript tests (optional, any editor)

They need Node.js 22 or later and no packages, and they do not need IntelliJ: any terminal works (IntelliJ's, VS Code's or plain PowerShell). There is no `package.json`, so do not run `npm install` (it fails with `ENOENT ... package.json`). From the `view` folder:

```powershell
node --test
```

It runs every file under `view\test` and ends with a summary. You will know it worked when the summary says `fail 0`. The starter ships only the JavaScript tests that pass without a signed-in browser (29 tests). The tests for `auth.js`, `api.js` and the signed-in pages come with `day3-solution`. In VS Code: File, Open Folder, choose `view`, then Terminal, New Terminal, and type the same command.

## What "incomplete but not crashing" means

The starter is designed to start and answer even though pieces are missing. Today the whole back end is finished, so nothing answers 501. Only the browser's sign-in is missing, and it fails closed: without L01 nothing is stored, so Home and Admin send you back to the sign-in page. Without L02 the Sign in button says `Error: This feature isn't built yet.` and calls nothing. Without L03 you reach Home but every protected call answers 401, because no token is sent. As you finish each `// TODO D3-Lnn`, one more step of signing in starts to work.

## Messages that look alarming but are expected

This is the summary. Each one is also explained at the step where it first appears.

- **`APPLICATION FAILED TO START` with a `PEERPAY_JWT_SECRET` or `PEERPAY_DB_PASSWORD` reason.** A safety check; no secret is printed. Fix `.env` (see "Check your `.env`").
- **`Responding 400 VALIDATION_FAILED`, `Request rejected by the framework: 400 (...)`, `Responding 403 ACCOUNT_FROZEN`, `Responding 422 INSUFFICIENT_FUNDS` (and `TOPUP_LIMIT_EXCEEDED`, `SELF_TRANSFER`, `RECIPIENT_FROZEN`, `TARGET_NOT_FREEZABLE`), `Responding 409 IDEMPOTENCY_KEY_REUSED` or `REQUEST_NOT_PENDING`, `Responding 404 NOT_FOUND`.** INFO lines, one per refused request, no stack trace. The refusals that come from a money move get a matching FAILURE audit row: INSUFFICIENT_FUNDS, SELF_TRANSFER, NOT_FOUND (on a send or an accept), IDEMPOTENCY_KEY_REUSED, ACCOUNT_FROZEN, RECIPIENT_FROZEN, TOPUP_LIMIT_EXCEEDED and REQUEST_NOT_PENDING. These are not audited: 400 validation errors (a bad amount, a missing key), TARGET_NOT_FREEZABLE, and FORBIDDEN.
- **`Idempotent-Replay: true` on an `HTTP 200`.** The repeat was recognised and nothing moved twice.
- **"This feature isn't built yet." on Sign in.** D3-L02 is not typed yet, or you only watched it. The browser shows it without calling the server. You get the code after class.
- **`Responding 401 UNAUTHENTICATED` and `RestAccessDeniedHandler : Responding 403 FORBIDDEN`.** As on Day 2.
- **No log line about a rollback or an audit row.** At the default log level the server prints none.
- **Red `Failed to load resource ... 400, 403, 422`** in the browser console, and a `404` for `/favicon.ico` (with `Request rejected by the framework: 404 (NoResourceFoundException)` in the log). The browser prints every error status in red.
- **A blocked inline script, inline event handler or frame** in the browser console (the control working; explained in "In the browser").
- **`[cid=none]`**, **`HV000001: Hibernate Validator ...`**, and **`HikariPool-1 - Starting...`** on the first request. As on Days 1 and 2.
- **A few deliberate `ERROR ... Unexpected error` stack traces** (and some `WARN ... PageNotFound` lines) in test runs, including `mvn -q package`. The exit code is the check.
- **Integration tests shown as skipped** in IntelliJ.
- **`[ERROR] Failed to execute goal ... spring-boot-maven-plugin ... exit code: 1`** after a start-up failure, and **`Process terminated with exit code: -1`** after stopping a run in a terminal. Read the `Reason:` line above, not the Maven line.

## The threats behind the T numbers

The comments you typed or read in the code, such as `// T29` or `(T33)`, are threat numbers. Each one names a thing that could go wrong, and the line it sits on is what stops it. The same table covers all three days. A "T" number is only a label: the idea is "what could go wrong, and what stops it?"

| T | What could go wrong | What stops it | Day |
|---|---|---|---|
| T1 | Bad data gets in when the app is bypassed or has a bug. | The database refuses it itself: CHECK, NOT NULL, foreign keys and unique constraints. | 1 |
| T2 | A hacked app wrecks the database. | The app's login can read and write rows but cannot change the structure. A separate owner role builds the tables. | 1 |
| T3 | Someone edits or deletes the evidence. | On the audit table, the app can add and read rows, and nothing else. | 1 |
| T4 | SQL injection or a bug turns a user into an admin or rewrites a password. | The app cannot update `role`, `handle`, `email` or the password hash. It can read the hash, because login needs it: that is a deliberate, accepted risk, made harder to exploit by slow BCrypt hashing and a 12-character minimum. | 1 |
| T5 | SQL injection. | Named parameters only, never SQL built from text. `LIKE` wildcards are escaped. | 1 |
| T6 | Secrets leak through source control. | `.env` is ignored by git, the examples hold placeholders, and the app refuses to start without real values. | 1 |
| T7 | A stolen copy of the database reveals passwords. | BCrypt hashes (cost 10). The hash is never returned or logged. | 1 |
| T8 | A long password is silently cut short. | A limit of 72 bytes (BCrypt reads no more), counted in bytes, and a minimum of 12 characters. | 1 |
| T9 | Signing up as an admin by adding extra fields. | The sign-up request has no role field, unknown fields are ignored, and the role is set by the server. | 1 |
| T10 | Making yourself an admin. | Admins come only from the seed. The seed passwords are generated when it runs and never stored in a file. | 1 |
| T11 | Error messages reveal internals. | Errors say little: a code, a safe sentence and a correlation id. No stack traces. | 1 |
| T12 | Two people register the same handle at the same moment. | A unique index decides. There is no "check, then insert". | 1 |
| T13 | Hostile text runs as a script on a page. | Server text is shown as text (`textContent`), never as markup. | 1, 3 |
| T14 | Trusting checks that only run in the browser. | The server checks everything again. | 1 |
| T15 | Other computers reach the demo. | The app listens on this computer only (`127.0.0.1`). | 1 |
| T16 | A forged or weak token. | A signing key of at least 32 random bytes from `.env`. The app refuses to start without it. | 2 |
| T17 | A token that claims "no algorithm", or a different one. | The decoder accepts HS256 only. | 2 |
| T18 | Replaying an expired token, or one from another issuer. | Expiry is checked with no allowance, and the issuer is checked. | 2 |
| T19 | CSRF (another site makes your browser act). | The token travels in a header, not a cookie, so another site cannot add it. CSRF protection is off on purpose, with the reason written down. | 2 |
| T20 | Learning which handles exist from the login answers. | The same answer for every failure, and BCrypt runs even for unknown handles so timing does not tell. | 2 |
| T21 | Guessing passwords. | Five failures lock the account for five minutes, counted in one atomic step. | 2 |
| T22 | A USER calls admin URLs. | A URL rule plus a second check inside the admin code. Everything not allowed is denied. | 2 |
| T23 | Changing an id to see someone else's data. | Your id comes from your token, never from the request, and every query filters by owner. | 2, 3 |
| T24 | Search leaks personal data. | Search shows handle, first name and last initial. Only admins see email. | 2 |
| T25 | Trusting a hidden Admin link. | Hiding a link is convenience. The server answers 403. | 2 |
| T26 | A script steals the token (a risk that remains). | `sessionStorage`, a 15-minute life, text-only rendering and the CSP reduce the risk but do not remove it. A script that runs from our own origin could still read the token. | 2, 3 |
| T27 | Changing a balance directly. | Balances change only in the code that writes ledger rows, a client-sent balance is ignored, and `CHECK (balance >= 0)`. (The app's login could technically update a balance: the rule rests on our code and the CHECKs.) | 3 |
| T28 | Abusing top-ups. | $1.00 to $1,000.00 each and $2,000.00 in 24 hours, added up under a lock. | 3 |
| T29 | Two payments spend the same dollars. | One transaction, a row lock, and the balance checked again after the lock. | 3 |
| T30 | Two payments wait on each other forever (deadlock). | Account rows are always locked in id order. | 3 |
| T31 | Negative, zero, tiny, huge or self-sent amounts. | Amount rules in the code and in the database. Sending to yourself is refused. | 3 |
| T32 | Rounding errors in money. | Exact decimals in the database and Java, amounts as text in JSON, no arithmetic in the browser. | 1, 2, 3 |
| T33 | A double-click or retry pays twice. | An idempotency key claimed first, a disabled button and one key per intent. | 3 |
| T34 | Reusing a key for a different payment. | The server compares a fingerprint of the request and answers 409. | 3 |
| T35 | Someone else accepts your request, or it is accepted twice. | Only the named payer can accept, the status is checked, and one request makes at most one payment. | 3 |
| T36 | A frozen user moves money. | The frozen flag is read from the database inside the lock, not from the token. | 3 |
| T37 | An admin reaches too far. | Admins have no account, money routes are for users only, only users can be frozen, and admin queries have no hash column. | 2, 3 |
| T38 | Hostile text in a memo runs as a script. | The memo is shown as text, and the CSP blocks inline script even if some got in. | 3 |
| T39 | Injected script does more harm; framing, MIME sniffing and referrer leaks. | The CSP, `frame-ancestors 'none'`, `nosniff` and `Referrer-Policy: no-referrer`. | 3 |
| T40 | Abuse leaves no trace. | An audit row for each registration, login and money action, successful or refused, with who, what, when and the outcome. | 1, 2, 3 |
| T41 | Secrets end up in the audit log. | Reason codes only. A failed login stores a handle only for a real user. | 1, 2 |
| T42 | Another origin abuses the API. | Same origin only, no CORS settings at all. | 1 |
| T43 | A NUL character causes a database error. | Memos and names reject it. | 1, 3 |
| T44 | A student commits or shows `.env`. | `.env` is ignored by git, and the README checks `git status`. | 1 |
| T45 | Setup or demo passwords show up in a SQL statement, query history or the server log. | Role passwords are typed only into pgAdmin dialogs. Demo passwords are generated inside the database when the seed runs, shown once in Messages, and never written into a statement. | 1 |

No control is perfect. Where a risk remains (T4, T26, T27), the table says so.

## Where things live

| Path (in the project folder) | What it is |
|---|---|
| `.env` | Your two secrets. Never committed, never shown on screen |
| `.env.example` | The template you copied to make `.env` |
| `app\` | The Java (Spring Boot) project. Open `app\pom.xml` as the Maven project |
| `app\db\` | Database scripts from Day 1 (nothing to run today, except `03` if you lost your passwords) |
| `app\src\main\java\com\peerpay\service\` | Today's main package: `IdempotencyService`, `TransferWorker`, `TransferService`, `AdminService`, plus the pre-built `MoneyRequestService` |
| `app\src\main\java\com\peerpay\security\SecurityConfig.java` | The filter chain and today's security headers |
| `app\src\main\java\com\peerpay\` (others) | `controller`, `repository`, `dto`, `error`, `config`, `validation` |
| `app\src\main\resources\application.properties` | Settings (no secrets) |
| `app\src\test\` | Java tests |
| `view\` | Pages, `css\app.css`, `js\` (today: `feed.js`, `money.js`, `intent-key.js`, `requests.js`, `admin-users.js`, `admin-audit.js`). The build copies them into the app |
| `view\test\` | JavaScript tests (`node --test` from `view`). Never served by the app |

## Setup (first time only)

Skip this if you finished Day 1 Setup on this computer. **First time: about 45 minutes. Ask your instructor for a setup call first. Run all four scripts, `00` to `03`, in order.** Everything here is done by hand, in IntelliJ and in pgAdmin. The **project folder** is the top folder you cloned. From Day 3 it holds `app` (the Java project, with `pom.xml`) and `view` (pages, CSS and JavaScript); `.env` goes next to them.

**Install first:** IntelliJ IDEA, Maven 3.9, PostgreSQL 18 with pgAdmin 4 (you need the `postgres` superuser password), and a browser. JDK 17 comes through IntelliJ (step 2).

1. **Open the project.** Your instructor gives you a Git address: File, New, Project from Version Control, paste it, pick an empty folder, Clone. Then run `git status` in the terminal (Alt+F12): it should say `nothing to commit, working tree clean`. Click "Trust Project". Then right-click `app\pom.xml` in the Project view and choose **Add as Maven Project** (or click "Load Maven Project" if IntelliJ offers it).
2. **Choose JDK 17.** File, Project Structure, Project, SDK: choose a JDK 17, or Add SDK, Download JDK, Version 17, Eclipse Temurin. Then File, Settings, Build, Execution, Deployment, Build Tools, Maven, Runner: set JRE to "Use Project JDK".
3. **Create `.env`.** In the Project view right-click `.env.example`, Copy; right-click the project folder, Paste, and name the copy `.env`. Generate two random values with the command in "Check your `.env`" above (run it twice). Paste one after `PEERPAY_JWT_SECRET=` and the other after `PEERPAY_DB_PASSWORD=`. Save. **Stop screen sharing first**, and never show or commit this file.
4. **Build the database in pgAdmin** (connect to your server as `postgres`):
   1. Right-click **Login/Group Roles**, Create, Login/Group Role. General: Name `peerpay_owner`. Definition: Password (any long value, never needed again). Privileges: **Can login?** ON; **Superuser?**, **Create roles?**, **Create databases?** OFF. Save.
   2. Repeat for `peerpay_app`. Its Password must be **exactly** the value after `PEERPAY_DB_PASSWORD=` in `.env`. If the role already exists, Cancel, then right-click it, Properties, Definition, set the Password again.
   3. Right-click **Databases**, Create, Database: Database `peerpay_demo`, Owner `peerpay_owner`. Save.
   4. Right-click `peerpay_demo`, **Query Tool**. File, Open File: `app\db\00-database-setup.sql`, press F5. Then do the same for `app\db\01-schema.sql`, `app\db\02-grants.sql` and `app\db\03-seed.sql`, each as a whole file, in that order. Leave auto-commit ON. Do not edit them.
   5. After `03`, open the **Messages** tab and write down the demo passwords (see "Your demo users"). Optional but useful: `app\db\04-what-the-app-cannot-do.sql` shows what the app role cannot do; run it one statement at a time after `SET ROLE peerpay_app;` and finish with `RESET ROLE;`.

   If a script stops with an error, it changed nothing: fix the cause and run the same file again. `You are connected to database "postgres". Right-click peerpay_demo in pgAdmin and open the Query Tool from there.` means you opened the Query Tool on the wrong database. `schema "peerpay" already exists` means `01` ran twice: to start over, right-click `peerpay_demo`, choose **Delete (Force)**, create it again (step 4.3) and run `00` to `03` again.

Questions? Ask your instructor. The security ideas in this course are always "what could go wrong, and what stops it?"
