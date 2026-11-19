# PR Workspace client

A simple JavaFX desktop client for the backend's `delete` branch.
The interface uses a light theme only. Administrator management lives in the
backend's web pages.

## Run

Use JDK 22 and the included Maven wrapper. If `JAVA_HOME` is not already set,
point it to your JDK installation, for example:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-22'
.\mvnw.cmd javafx:run
```

Start the backend with `python run.py`, then sign in or create an account.
The default API address is `http://127.0.0.1:8000`. Change it on the sign-in
screen or set `API_URL` before launching. Tokens stay in memory and are cleared
on sign-out; passwords and database/model secrets are not saved by the client.

## Screens

| Screen | Features |
| --- | --- |
| Account | Register, sign in/out, edit profile, change password, read current credits |
| Projects | Create/edit/delete projects, join by code, open the project workspace |
| Private tasks | Create, read, update, delete, filter, and page through your own tasks |
| Project tasks | Every member can read; only the project manager can create, assign, edit, and delete |
| Members | View members; managers search/add/remove members and create/edit/copy joining codes |
| Repositories | Managers manage repository links; members view PR labels/status and request AI analysis |
| Database & SQL | Manage connection settings, inspect schema, generate SQL, review/execute it, save queries, and inspect run results |
| AI models | Add/edit/delete your models, browse active shared models, send a message to a selected model |
| Credits & plans | Read balance, purchase a plan, view purchase history, redeem a code |
| People | Search users by name/email and start a direct conversation |
| Messages | Direct/project messages, edit/delete your own messages, read older pages |
| Support | Open tickets, send replies, read support messages and current ticket status |

Project tools are inside the project workspace. The project owner is the manager;
administrator status does not provide project management rights. Database
connections and saved queries can be edited by their creator or the manager.
Managers can see all project query runs; other members see their own.

Messages and support replies refresh every five seconds while their screen is
open. Polling stops when navigating away or signing out. Network requests run
off the UI thread. Errors from the backend are shown in the status area.

Shared admin models cost 3 app credits per use. Personal models consume no app
credits; any provider charges are separate. Generating SQL never executes it:
review the SQL and choose Execute. Use Run saved query to record usage against
a saved query. Deleting a saved query also deletes its run history.

Plan purchases currently record a paid purchase and add credits immediately;
the backend has no payment-provider integration. PR analysis is returned for
the current request and is not stored as review history.

## Administration

Open the running backend's `/admin` page (normally
`http://127.0.0.1:8000/admin`) to manage users, plans, redeem codes, prompts,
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

`.mvnw.cmd test` compiles the client and tests. The desktop integration tests
run when `WORKSPACE_TEST_*` variables provide an isolated backend URL, fixture
user tokens, and project/model/database IDs; otherwise they are skipped.
They exercise task forms and permissions, model charges, SQL result tables,
PR analysis requests, message/support polling, and light-only navigation.
