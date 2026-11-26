# PR Workspace client

A simple JavaFX desktop client for the backend's `delete` branch.
The interface uses a light theme only. Administrator management lives in the
backend's web pages.

Login and account creation use matching full-screen forms with a branded side
panel. Registration asks for your name, email and password, then returns to
login with the email filled in. Server errors appear below the form.

## Authentication

The app starts at login each time. `api/Auth.java` has only `register` and
`login`. The form runs the request in a background JavaFX `Task` so the window
stays responsive. A successful login saves the token and opens Dashboard.

`storage/TokenStorage.java` has three methods: `saveToken`, `getToken` and
`clearToken`. It saves the token in `%USERPROFILE%\.pr-workspace\token`.
**Account → Sign out** deletes the token and returns to login.
All requests use `Constants.API_SERVER_URL`.

## Single-file Windows application

Distribute only `target/delete/application.exe`. Double-click it to start
PR Workspace. The app and Java runtime are embedded inside this one file;
no ZIP extraction, Java installation, or accompanying folders are required.

On first launch it automatically extracts its bundled runtime to
`%LOCALAPPDATA%\PRWorkspace\portable\<package-hash>`. Later launches reuse
that cache. Each changed package gets its own cache, and an interrupted
extraction is retried. No login details are stored there by the client.
The small launcher uses the Windows .NET Framework; the client uses its
bundled Java runtime.

The app connects to `http://127.0.0.1:8001`.
Start the backend with `docker compose up -d` from its folder, then sign in or create an account.

To rebuild on Windows with JDK 22:

```powershell
.\build-portable.ps1
```

You can pass `-JdkPath 'C:\Program Files\Java\jdk-22'` if needed.
The script creates the JavaFX runtime and embeds it in `application.exe`
using the Windows .NET Framework C# compiler.
The folder and ZIP under `target/delete` are intermediate build outputs;
the single `target/delete/application.exe` is the file to share.
Generated packages remain ignored by Git.

## Run from source

Install JDK 22, then run:

```powershell
.\run.ps1
```

The launcher finds the installed JDK when `JAVA_HOME` is unset and starts the
included Maven wrapper. It does not change your system environment. You can
also run `.\mvnw.cmd javafx:run` when `JAVA_HOME` is already configured.

Sign in or create an account. The client connects directly to
`http://127.0.0.1:8001`; there is no API-address field on the
login screen. The API base address excludes `/docs`, which is the documentation
page. If the backend is unavailable, the client shows a connection message.

Project settings live in
`src/main/java/com/aniruddho_roy/delete/delete/additional/Constants.java`:
the application name, API server URL, fixed 1220 × 820 window size, light
stylesheet, sidebar/login widths, database defaults, polling interval, page size,
AI credit cost, and timeouts.
Edit that file and rebuild to change these settings. The main window cannot
be resized.

All custom colors are in the `COLORS` palette in `Constants.java`. Change a
palette value, rebuild, and restart the client. `Theme.java` combines that
palette with the layout rules in `css/light.css`; dialogs and popups use the
same palette. The app always uses the light theme.

Tokens stay in memory and are cleared on sign-out; passwords and database/model
secrets are not saved by the client.

Projects, tasks, models, and Database & SQL share the same reusable card layout.
Database ports can be typed directly; the form accepts whole numbers from 1 to 65535.

## Screens

| Screen | Features |
| --- | --- |
| Account | Profile, credits, total projects, owned models, saved queries, SQL runs, and recorded PR-analysis totals |
| Projects | Create/edit/delete projects, join by code, open the project workspace |
| Private tasks | Create, read, update, delete, filter, and page through your own tasks |
| Project tasks | Every member can read; only the project manager can create, assign, edit, and delete |
| Members | View members; managers search/add/remove members and create/edit/copy joining codes |
| Repositories | Managers manage repository links; members page through PR labels/status and request AI analysis |
| Database & SQL | Manage connection settings, inspect schema, generate SQL, review/execute it, save queries, and inspect run results |
| AI models | Manage your model settings and browse a minimal system-model list; models are used only for PR analysis or SQL |
| Credits & plans | Read balance, purchase a plan, view purchase history, redeem a code |
| People | Search users by name/email and start a direct conversation |
| Messages | One-to-one chats with message bubbles, edit/delete your own messages, and read older pages |
| Support | Open tickets, send replies, read support messages and current ticket status |

Project tools and the project Messages tab are inside the project workspace. The project owner is the manager;
administrator status does not provide project management rights. Database
connections and saved queries can be edited by their creator or the manager.
Managers can see all project query runs; other members see their own.

Database connections support MySQL without SSL. Enter the hostname (without
`mysql://`), port, database name, username, and password for your database.
The host field starts blank; local or remote hosts work when reachable from
the backend. Servers that require SSL and PostgreSQL connections (including
Neon and Prisma Postgres) are not supported.

For the local backend Compose setup, use `localhost` or `127.0.0.1`, port
`13309`, database `test_database`, user `test_user`, and password
`test_password`. The local backend maps loopback hosts to the Docker host.
The direct Docker address `mysql_test:3306` also works. Host tools such as
MySQL Workbench use `127.0.0.1:13309`.

For a remote MySQL database, enter its actual hostname, port and credentials.
To use Render again, set `API_SERVER_URL` in `Constants.java` to
`https://project-backend-vopy.onrender.com` and rebuild. A remote backend
cannot access a database on your computer through `localhost` or Docker
service names.

Messages and support replies refresh every five seconds while their screen is
open. Polling stops when navigating away or signing out. Network requests run
off the UI thread. Errors from the backend are shown in the status area.

The account summary counts your own activity across projects. PR analysis
totals track successful analyses since activity tracking was enabled; earlier
unrecorded analyses are not included. The backend requires the one-time
`migrate_account_stats.sql` migration when updating an existing database.

Each AI model has a friendly **Name** (for example, `My Gemini model`) and a
**Model name** containing the provider's exact identifier (for example,
`gemini-3.5-flash-lite`). Renaming the friendly name does not change the provider
identifier. SQL and PR model pickers show the friendly name and credit cost.

The AI model screen shows detailed settings only for models you own. System
models show their name, availability, and credit cost; API keys stay write-only.

System models cost 3 app credits for each PR analysis or SQL generation. The
model picker checks the available balance and shows an explicit warning when
it is insufficient. A server-side HTTP 402 also opens a warning dialog. Personal models consume no app
credits; any provider charges are separate. Generating SQL never executes it:
review the SQL and choose Execute. Use Run saved query to record usage against
a saved query. Deleting a saved query also deletes its run history.

Only open pull requests are fetched, one page at a time. Use Older and Newer;
Refresh returns to the newest page. Each page contains up to 50 requests.

Plan purchases currently record a paid purchase and add credits immediately;
the backend has no payment-provider integration. PR analysis text is returned for
the current request; the account summary tracks successful analysis counts.

## Administration

Open the running backend's `/admin` page (normally
`http://127.0.0.1:8001/admin`) to manage users, plans, redeem codes, prompts,
shared models, and support tickets. The desktop app has no admin management
screens.

## Branches and local notes

This branch was created from `main`. Maven files, source/resource folders, and
ignored local files were preserved. The branch builds into `target/delete` so
previous ignored build files stay intact.

Use `git switch main` to return to the original frontend. `task.md` is ignored
on this branch and records completion timestamps. The original main branch
tracks `task.MD`, which is the same filename on Windows, so the new task log is
also backed up locally in `.git/delete-task.md`. After switching back to
`delete`, restore the new notes if needed with:

```powershell
Copy-Item -LiteralPath .git/delete-task.md -Destination task.md
```

## Verification

`.\mvnw.cmd test` compiles the client and runs isolated database and model form tests without a server. The desktop integration tests
run when `WORKSPACE_TEST_*` variables provide an isolated backend URL, fixture
user tokens, and project/model/database IDs; otherwise they are skipped.
They exercise task forms and permissions, model charges, SQL result tables,
PR analysis requests, message/support polling, and light-only navigation.
