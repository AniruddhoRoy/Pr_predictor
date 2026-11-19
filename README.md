# PR Workspace client

A simple JavaFX desktop client for the backend's `delete` branch. The interface
uses a light theme. Admin management is served by the backend web pages.

## Run

Use JDK 22 and the included Maven wrapper:

```powershell
.\mvnw.cmd javafx:run
```

Start the backend with `python run.py`, then sign in or create an account.
The default API address is `http://127.0.0.1:8000`. Change it on the sign-in
screen or set `API_URL` before launching. Tokens are held in memory and cleared
on sign-out; passwords and database/API secrets are not saved by the client.

The branch builds into `target/delete` so previous ignored build files stay intact.
Switch back with `git switch main` after committing your work. The ignored
`task.md` contains local progress notes and is not part of commits.
