# PeerPay, Day 1: data tier and safe registration

PeerPay is a small, fictional peer-to-peer payments app. It uses no real money and no real people. You build it over three days to learn how to write secure code at every layer: database, back end, and browser.

**One project folder for all three days.** You open this folder in IntelliJ once. Later days arrive as snapshots (git tags) in this same folder: see "Taking a later snapshot, or catching up" below. Your `.env` file survives every switch. Why one folder with tags: your `.env` and IntelliJ settings stay put, and each day starts from a known-good copy instead of everyone's half-finished code.

**Which snapshot am I in?**
- **Starter** (`day1-starter`, what you get before class): some code is missing, marked `// TODO D1-Lnn`. Your instructor writes it live on the shared screen and you type along from the screen. Some blocks the instructor will paste to save time. You can watch those instead of typing them. If you only watched a pasted block, later checks that need it show `Not done yet` or a 501: that is expected, and you get the code after class. The app still runs. Until you finish the steps, registering answers 501 "This feature isn't built yet."
- **Solution** (`day1-solution`, released after class): the finished code. If you are reading this in the solution, the code is complete: read it, run it, and compare it with your own work. Comments that start with `// LIVE` (followed by BEGIN, END or STUB) mark the blocks typed live in class; ignore them.

**Names in code comments.** FR = functional requirement, NFR = non-functional requirement, T = threat number in the project's threat table (for example `T5`). References like "Architecture 1.2" or "UI-Spec 4.0" point to the course design documents; you do not need them.

**Errors are normal.** Red text, a failed step or a typo on the first try is part of the day, not a sign you did something wrong. Read the first `ERROR` line, check the list "Messages that look alarming but are expected" below, and then ask.

## What Day 1 covers

- A database that refuses bad data and gives the app only the access it needs.
- Safe SQL, with no string-built queries.
- Registration: validation, password hashing, duplicate handling, and an audit trail.
- Error messages that help users without helping attackers.
- A registration page that shows server text safely.

## Before class: what to install

- **IntelliJ IDEA** (Community or Ultimate).
- **JDK 17.** You do not install it by hand: IntelliJ downloads it for you in Setup step 2.
- **Maven 3.9.** You already have it.
- **PostgreSQL 18** running on `localhost:5432`, with **pgAdmin 4 (version 8 or 9)**. You need the password of the `postgres` superuser (you chose it when you installed PostgreSQL).
- A browser. Network access the first time you build, so Maven can download libraries.

**Strongly recommended before class (about 45 minutes):** do Setup steps 1 to 4 **up to and including script `01-schema.sql`**. That gets everything installed and working before the day starts. **Do not run `02-grants.sql` or `03-seed.sql` before class**: your instructor has you run them in class, when they come up. If you cannot do the pre-work, you are still fine: the first part of class (about 45 minutes) walks through the same steps, and you follow along.

**Keyboard routes.** Maven tool window: View, Tool Windows, Maven. Stop a running app: Ctrl+F2. Right-click on anything (Project view, pgAdmin tree): select it and press Shift+F10, or the Menu key.

## Setup (once)

Everything here is done by hand, in IntelliJ and in pgAdmin. In this README the **project folder** means the folder that holds `pom.xml`.

### 1. Open the project in IntelliJ

1. Your instructor gives you a Git address. In IntelliJ choose File, New, Project from Version Control, paste the address, pick an empty folder, and click Clone. (Do not copy the files by hand: later days arrive through git.)
2. Click "Trust Project" if IntelliJ asks.
3. Check the clone. Open IntelliJ's terminal (Alt+F12) and run:
   ```powershell
   git status
   ```
   You should see `On branch main` and `nothing to commit, working tree clean`. If git says `not a git repository`, you opened a copy rather than a clone: tell your instructor.
4. If IntelliJ shows "Maven project needs to be imported" (or a small Maven banner), click "Load Maven Project". Otherwise open the Maven tool window (right edge, the `m` icon) and click the Reload All Maven Projects button.

### 2. Choose JDK 17

1. File, Project Structure, Project. Open the **SDK** list.
2. If a JDK 17 is listed, choose it. If not: Add SDK, Download JDK, Version 17, Vendor Eclipse Temurin, then Download.
3. Set **Language level** to 17 and click OK.
4. Make Maven use the same JDK: File, Settings, Build, Execution, Deployment, Build Tools, Maven, Runner, and set **JRE** to "Use Project JDK".

You will know it worked when the Maven tool window reloads without an error.

> **Looks alarming, is expected: the JDK warning.** If Maven ends up on JDK 24 or newer, the app prints four `WARNING: A restricted method in java.lang.System has been called` lines at start-up. The app is fine, but go back to this step so your screen matches the instructor's.

### 3. Create `.env` and generate your secrets

`.env` holds two secret values. It lives beside `pom.xml`, git ignores it, and you never commit it or show it on screen. **Stop screen sharing before you do this step.**

1. In IntelliJ's Project view, right-click `.env.example` and choose Copy. Right-click the project folder (the top line of the Project view) and choose Paste. When IntelliJ asks for a new name, type `.env` and click OK. (Keyboard: select the file, Ctrl+C, then Ctrl+V.) To confirm git ignores it, run `git check-ignore .env` in the terminal: it prints `.env`. (The file's name also shows in a different colour in the Project view, but do not rely on colour alone.)
2. Open IntelliJ's terminal (Alt+F12). Check the tab says PowerShell (or Git Bash, if that is the one you use); if it says anything else, open a new PowerShell tab with the plus button. You need two random values. This command prints one. It is plain text on purpose, so it is not a button: type or paste it, press Enter, and run it **twice**, once for each value.

   Windows PowerShell:
   ```text
   $b = New-Object byte[] 32; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
   ```
   Git Bash (if that is your terminal):
   ```text
   openssl rand -base64 32
   ```
   Each run prints one line of 44 characters ending in `=`.
3. **Generate the JWT secret.** (A JWT, JSON Web Token, is a signed piece of text that proves who you are. Day 2 builds and checks them. The secret is the key that signs them.) Open `.env`. Paste one value after `PEERPAY_JWT_SECRET=`, replacing the placeholder text. Day 2 is the first day that uses it, but you set it now so you edit this file only once.
4. Paste the other value after `PEERPAY_DB_PASSWORD=`. This is the **database password** for the app. You type the same value into pgAdmin in step 4.
5. Save. There are no spaces around `=` and no quotes. Both lines look like `KEY=value`.

Do not paste either value into chat, and do not leave them anywhere else. If you lose them, make new ones and repeat this step.

> **Looks alarming, is expected: missing `.env`.** If `.env` is missing or still empty, start-up stops with `APPLICATION FAILED TO START` and `PEERPAY_DB_PASSWORD is not set (unresolved placeholder). Copy .env.example to .env next to pom.xml (README, Setup) and fill it in ...`. This is a safety check, and no secret is printed. Fix: make sure `.env` is in the project folder next to `pom.xml`, with a value after `PEERPAY_DB_PASSWORD=`. Afterwards Maven adds `[ERROR] Failed to execute goal ... spring-boot-maven-plugin ... exit code: 1` and some help links; that is just Maven reporting the same stop. Do not read that first `ERROR` line (it can be an empty line from the failure reporter): read the `Description:` and `Reason:` lines above it.

### 4. Build the database in pgAdmin

You build one database, `peerpay_demo`, with two roles. `peerpay_owner` owns the tables and runs the setup scripts. `peerpay_app` is the only login the app uses, and it will be allowed very little. You type each role's password once, in a dialog, never in query text.

**Create the roles.** Connect to your server as `postgres` first (pgAdmin asks for the superuser password).

1. In the pgAdmin tree, open Servers, then your server. Right-click **Login/Group Roles**, choose Create, then Login/Group Role.
2. General tab: Name `peerpay_owner`.
3. Definition tab: Password. Generate a **third** value with the step 3 command and paste it here. This role's password is never needed again, but keep it in your password manager or notebook in case.
4. Privileges tab: **Can login?** ON. **Superuser?**, **Create roles?** and **Create databases?** all OFF (these are the defaults). Click Save.
5. Repeat steps 1 to 4 for Name `peerpay_app`. For its Password, type **exactly the same value** you put after `PEERPAY_DB_PASSWORD=` in `.env` (copy it from there).

> **If a role already exists** (the dialog says `role "peerpay_owner" already exists`, for example from an earlier attempt): click Cancel. Right-click that role, choose Properties, open the Definition tab, set the Password again, and Save. For `peerpay_app` the password must equal `PEERPAY_DB_PASSWORD` in `.env`. If it does not, the app later fails with `FATAL: password authentication failed for user "peerpay_app"`. Also check the Privileges tab matches step 4.

**Create the database.**

6. Right-click **Databases**, choose Create, then Database.
7. General tab: Database `peerpay_demo`, Owner `peerpay_owner`. Click Save.

**Run the first two scripts (before class).** The files are in the project's `db` folder. Run each as a whole file, from a Query Tool opened on `peerpay_demo`, not on `postgres`.

8. Right-click `peerpay_demo` in the tree and choose **Query Tool**.
9. In the Query Tool choose File, Open File (or the folder icon), and pick `db\00-database-setup.sql`. Press **F5** (Execute script) to run the whole file. Leave auto-commit ON (the default). It ends with a small grid of the two roles.
10. Open `db\01-schema.sql` in the same way and run it with F5. It ends with a grid that lists the tables.

**Check the app login (quick, worth doing now).** This proves the `peerpay_app` password matches your `.env`, so a mistake shows up today instead of in the middle of class.

11. Right-click **Servers**, choose Register, then Server. General tab: Name `peerpay_app check`. Connection tab: Host `localhost`, Port `5432`, Maintenance database `peerpay_demo`, Username `peerpay_app`, Password the same value as `PEERPAY_DB_PASSWORD` in `.env`, and leave **Save password** OFF. Click Save. **Stop screen sharing while you type the password.** If the new server connects and you can open `peerpay_demo` in the tree, the login works. If it says `password authentication failed`, set the `peerpay_app` role's password again (the box above) and try once more. You can delete this server entry afterwards.

**Stop here before class.** The next two scripts are run **in class, when your instructor says**.

**Run the last two scripts (in class).**

12. Open `db\02-grants.sql` and run it with F5. It ends with a grid of what `peerpay_app` may do, table by table. Running it again is safe.
13. Open `db\03-seed.sql` and run it with F5. Open the **Messages** tab (next to Data Output) and read the demo passwords. **Write them down** (see the next box). Run it **once**: running it again gives new passwords and the old ones stop working.

Do not edit files 01, 02 or 03 (and nothing in `00`). They begin with `SET ROLE peerpay_owner;` on purpose, so everything is created by the owner role, and they end with `RESET ROLE;`.

> **Looks alarming, is expected: `NOTICE: DEMO PASSWORDS (shown once, write them down)`.** The seed script makes random passwords for five fictional demo users and shows them once in the Messages tab. The `demo_admin` line is the administrator's password. The `demo_alice, demo_bob, demo_carol, demo_dave` line is one password shared by those four users:
> ```
> NOTICE:  ------------------------------------------------------------
> NOTICE:  DEMO PASSWORDS (shown once, write them down)
> NOTICE:    demo_admin                                 : <20 chars>
> NOTICE:    demo_alice, demo_bob, demo_carol, demo_dave: <20 chars>
> NOTICE:  Lost them? Run 03-seed.sql again for new ones.
> NOTICE:  ------------------------------------------------------------
> ```
> A NOTICE is not an error. The passwords are never stored in any file. If you lose them, run `03-seed.sql` again: you get new ones, the old ones stop working, and balances are kept. Day 2 uses these passwords to sign in.

**If a script stops with an error.** A file that stops with an error changes nothing, so you can fix the cause and run the same file again.

- **`You are connected to database "postgres". Right-click peerpay_demo in pgAdmin and open the Query Tool from there.`** You opened the Query Tool on the wrong database. Close that tab and open a new one from `peerpay_demo` (step 8).
- **`You are connected as "...", not as the postgres superuser.`** Use the Query Tool on the server connection you made as `postgres`.
- **`Role ... does not exist`, or a message about Can login, Superuser or the database owner** from `00`. A role or the database was created with the wrong values. Fix it in its Properties dialog (steps 1 to 7).
- **`schema "peerpay" already exists`** when you run `01` again. To start over: right-click `peerpay_demo`, choose **Delete (Force)**, create the database again (steps 6 and 7), and run `00` and `01` again (and `02` and `03` once your instructor tells you).

## Class activity: what the app cannot do (`04`)

Your instructor runs this on the shared screen and you follow along. It shows what the `peerpay_app` role can and cannot do. Do **not** run this whole file at once. Some statements work and some are refused: **predict each one before you run it.** The answers are in an ANSWER KEY comment at the bottom of the file. Do not scroll down to it until you have predicted.

1. Open a Query Tool on `peerpay_demo` and open `db\04-what-the-app-cannot-do.sql`.
2. Highlight the line `SET ROLE peerpay_app;` and press F5. You are now acting as the app.
3. Highlight **one statement at a time**, in the order your instructor gives (the instructor will run the `password_hash` one last), and press F5. Read the result in the Data Output or Messages tab before you go on.
4. When you finish, highlight `RESET ROLE;` and run it.

> **Looks alarming, is expected: red errors in the Messages tab.** Some statements in this file are refused by the database. That is the lesson: the database refuses what the grants do not allow. Nothing in this file changes your data.

## Build and run

Use the Maven tool window (right edge, the `m` icon). Open the PeerPay project, then:

- **Build:** Lifecycle, double-click **package**.
- **Run:** Plugins, spring-boot, double-click **spring-boot:run**. Stop it with the red square in the Run window. (Stopping a run in a terminal with Ctrl+C can print `Process terminated with exit code: -1`; that is expected.)

Or use `mvn` in IntelliJ's terminal, from the project folder:

```powershell
mvn -q package
mvn -q spring-boot:run
```

A terminal's `mvn` uses the Java that your computer's `JAVA_HOME` names, which may be newer than 17. Run `mvn -v` once. If it does not say `Java version: 17.x`, either run this once in that terminal tab (put the JDK 17 folder shown in File, Project Structure, SDKs between the quotes), or use the Maven tool window, which uses the project JDK when Runner JRE is "Use Project JDK" (Setup step 2):
```text
$env:JAVA_HOME = '<JDK 17 folder>'
```

> **Looks alarming, is expected: `-q` means quiet.** `mvn -q package` prints almost nothing when it works (at most one `HV000001: Hibernate Validator` version line). Silence is success in the starter. (In the solution, `package` also runs the tests, so you will see the deliberate `ERROR` traces described under "Run the tests".) If you are unsure, check the exit code: `$LASTEXITCODE` in PowerShell (or `echo $?` in Git Bash) should print `0`. If `mvn -v` shows a Java version other than 17, use the Maven tool window instead (Setup step 2).

`spring-boot:run` keeps running. You will know it worked when the log says `Started PeerPayApplication in 2.1 seconds` (your time will differ). Open http://127.0.0.1:8085. You should see "Welcome to PeerPay". The app listens on this computer only. After you change a `.java`, `.js` or `.html` file, stop and run it again.

> **Looks alarming, is expected: `[cid=none]`** in start-up log lines, such as `INFO [cid=none] ...`. The correlation id is a short code the server gives each request so its log lines can be matched to it. It exists only while a request runs. During a request you will see a long id there.

> **Looks alarming, is expected: no database lines at start-up.** The log shows no `HikariPool` line when the app boots, because the app connects to the database on the first request that needs it. You will see `HikariPool-1 - Starting...` and then `Start completed` on your first registration. That also means a wrong database password does not stop start-up: it shows up as a 500 on the first registration, and the log says `FATAL: password authentication failed for user "peerpay_app"`. Fix: the password of the `peerpay_app` role in pgAdmin (Properties, Definition) must equal `PEERPAY_DB_PASSWORD` in `.env`. Set the role's password again, then restart the app.

### Quick check (PowerShell)

With the starter running, in a second terminal tab (check it says PowerShell; open a new PowerShell tab if not). The first line defines a small helper named `reg` that sends a registration and prints the status line, the correlation id and the body. Run both lines:

```powershell
function reg($j) { try { $r = Invoke-WebRequest -UseBasicParsing -Method Post -Uri http://127.0.0.1:8085/api/auth/register -ContentType 'application/json' -Body $j; $c = [int]$r.StatusCode; $h = $r.Headers['X-Correlation-Id']; $b = $r.Content } catch { $x = $_.Exception.Response; if (-not $x) { return $_.Exception.Message }; $c = [int]$x.StatusCode; $h = $x.Headers['X-Correlation-Id']; $b = $_.ErrorDetails.Message; if (-not $b) { $b = (New-Object IO.StreamReader($x.GetResponseStream())).ReadToEnd() } }; 'HTTP ' + $c + '   X-Correlation-Id: ' + $h; $b }
reg '{"handle":"zoe_demo","firstName":"Zoe","lastName":"Zhang","email":"zoe@example.test","password":"demo-pass-12345"}'
```
You will know it worked when the first line is `HTTP 501` and the body contains `"detail":"This feature isn't built yet."` and `"code":"NOT_IMPLEMENTED"`. After you finish the registration code, the same call answers `HTTP 201`. The helper lasts only as long as that terminal tab, so run the first line again in a new tab.

> **Looks alarming, is expected: `Responding 501 NOT_IMPLEMENTED`, `Responding 400 ...`, `Responding 409 CONFLICT`** in the server log. The error handler writes one INFO line for each error it answers. It has no stack trace and is not a crash.

## Check your repositories (starter)

After you type the three repository blocks (D1-L01 to D1-L03), run this check. It uses your `peerpay_demo` database and your `.env`:

```powershell
mvn -q test -Dtest=RepositoryCheck
```
(Or in IntelliJ: open `RepositoryCheck`, right-click the class name, and choose Run.) It writes one new row through each of your three repositories and reads it back, then rolls everything back, so no rows are left in your database. Before you have typed the code it fails with messages like `Not done yet: TODO D1-L01. Type that block into UserRepository.insert (D1-L01) ...`. When your code is right it ends quietly with exit code 0 (you will see some `INFO` log lines, no failure and no `ERROR`). If a message says "check the column names in UserRepository.insert (D1-L01)", compare the column list in your SQL with the instructor's screen.

`RepositoryCheck` is not part of `mvn package` or `mvn test` on purpose, so the starter always builds. You run it by name.

> **Looks alarming, is expected: a failing check ends with about 15 lines of `[ERROR] Failed to execute goal ... maven-surefire-plugin ...` and a hint about the `-e` and `-X` switches.** That is just Maven reporting that a test failed. Read the `Not done yet: ...` line above it.

## Run the tests

In the Maven tool window choose Lifecycle, **test**, or in the terminal:

```powershell
mvn -q test
```
`mvn test` and `mvn package` need no database. The starter ships a small set of tests that already pass. The solution has the full set.

**Running the tests from IntelliJ instead** (right-click the `src\test\java` folder, **Run 'All Tests'**) also works. Tests whose names end in `IntegrationTest` show as **skipped** (grey), not failed: they belong to your instructor's separate test database. `RepositoryCheck` runs too and uses `peerpay_demo`; in the starter it fails with `Not done yet` until you finish the repository blocks.

> **Many tests fail with `Mockito cannot mock this class` or `Could not modify all classes`?** IntelliJ is running the tests on a JDK newer than 17. Open **File, Project Structure, Project**, set **SDK** to your JDK 17 (Setup step 2), click **OK**, and run the tests again. You do not need to restart IntelliJ.

> **Looks alarming, is expected: two `ERROR ... Unexpected error` stack traces** in the solution's test run (an `IllegalStateException`). Two tests throw on purpose to prove the client gets a generic 500. A newer JDK may also print a Mockito "dynamic agent loading" warning. Both are harmless. The run is good when `mvn test` (without `-q`) ends with `Failures: 0, Errors: 0` and `BUILD SUCCESS`, or `mvn -q test` exits with code 0.

## What "incomplete but not crashing" means

The starter is designed to start and answer even though pieces are missing. Each missing piece throws a "not implemented" error, and the app turns that into a clean 501 reply: "This feature isn't built yet." The page may show it as "Error: This feature isn't built yet." The word "Error" is just the page's notice style. As you finish each `// TODO D1-Lnn`, more of the app starts to work.

## Taking a later snapshot, or catching up

Each day's starter and solution is a **tag**: a named snapshot of the whole project, kept in the shared git repository. The tags are `day1-starter`, `day1-solution`, `day2-starter`, `day2-solution`, and so on. `git fetch --tags` downloads the list of tags. `git reset --hard <tag-name>` makes your folder match one of them.

**During class there is no catch-up step.** If you fall behind, keep following the shared screen and watch. Do not switch snapshots in the middle of class. After class take that day's solution tag to see the finished code. The next morning's starter already contains the finished previous day, so you start level.

To take a snapshot, open IntelliJ's terminal (Alt+F12). It must open in the folder that holds `pom.xml` (the path in the prompt shows it). Type these two lines. They are plain text on purpose, because the second one throws away your local changes:

```text
git fetch --tags
git reset --hard <tag-name>
```

Replace `<tag-name>` with the tag you were told, for example `day1-solution` after class today. Then, in the Maven tool window, click Reload All Maven Projects.

- **You will know it worked** when the second command prints `HEAD is now at ...`.
- **`unknown revision`** (or `ambiguous argument`) means that tag has not been published yet. Wait for your instructor's message, then run `git fetch --tags` again.
- `git reset --hard` replaces the tracked project files and discards any edits you made to them, by design. If you want to keep your own version of a file, copy it somewhere else first.
- Do not run `git clean`. It deletes files that git does not track, and `.env` is one of them.
- **Your `.env` stays.** Git ignores it, so switching snapshots never touches it. You set it up once on Day 1 and do not repeat it.
- You never commit in this project. Right after you take a snapshot, `git status` reads `On branch main` and `nothing to commit, working tree clean`. While you type, it lists the `.java` and `.js` files you changed, but it must never list `.env`. If it does, stop and tell your instructor.

## Messages that look alarming but are expected

This is the summary. Each one is also explained at the step where it first appears.

- **Missing `.env`.** Start-up stops with `APPLICATION FAILED TO START` and `PEERPAY_DB_PASSWORD is not set (unresolved placeholder). Copy .env.example to .env next to pom.xml ...`. This is a safety check, and no secret is printed (Setup step 3).
- **`NOTICE: DEMO PASSWORDS (shown once, write them down)`** in pgAdmin's Messages tab after `03-seed.sql` (run in class). A NOTICE, not an error (Setup step 4).
- **Red errors** (`permission denied` or `must be owner`) on some statements of `04-what-the-app-cannot-do.sql` as `peerpay_app`. That is the lesson.
- **`[cid=none]`** in start-up log lines. The correlation id exists only while a request runs.
- **Four `WARNING: A restricted method ...` lines** at start-up. Maven is running on a newer JDK than 17 (Setup step 2).
- **`HV000001: Hibernate Validator 8.0.1.Final`** after `mvn -q package`. A version line, not an error.
- **Silence after `mvn -q ...`.** Quiet mode prints nothing on success. Check the exit code.
- **`HikariPool-1 - Starting...`** on the first request, and a 500 on the first registration if the `peerpay_app` password does not match `.env`.
- **`Responding 4xx ...` INFO lines** in the server log. One line per error answered.
- **Two deliberate `ERROR ... Unexpected error` stack traces** in the solution's test run.
- **Red `Failed to load resource ... 400` or `409`** in the browser console after a rejected form. The browser prints every error status in red. The page still handles it.

## Where things live

| Path (in the project folder) | What it is |
|---|---|
| `.env` | Your two secrets. Never committed, never shown on screen |
| `.env.example` | The template you copied to make `.env` |
| `db\` | Database scripts: `00` checks and connection rules, `01` schema, `02` grants, `03` seed, `04` the "what the app cannot do" activity |
| `src\main\java\com\peerpay\` | Back end: `repository`, `service`, `controller`, `dto`, `error`, `config`, `validation` |
| `src\main\resources\application.properties` | Settings (no secrets) |
| `src\main\resources\static\` | Pages, `css\app.css`, `js\` |
| `src\test\` | Tests (`RepositoryCheck` is the early check for the repositories) |

Questions? Ask your instructor. The security ideas in this course are always "what could go wrong, and what stops it?"
