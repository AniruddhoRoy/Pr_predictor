package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class RepositoriesPage extends VBox {
    final Main app; final JsonNode project; final String path;
    final TableView<JsonNode> repos = table("Name", "name", "GitHub repository", "repo_url", "Default branch", "default_branch");
    public RepositoriesPage(Main app, JsonNode project) {
        this.app = app; this.project = project; path = "/projects/" + id(project) + "/repositories";
        var actions = bar(button("Refresh", this::reload), primary("View pull requests", () -> {
            var repo = selected(repos); if (repo != null) app.show(() -> new PullRequestsPage(app, project, repo));
        }));
        if (text(project, "owner_id").equals(app.userId())) actions.getChildren().addAll(button("Add repository", () -> edit(null)),
                button("Edit repository", () -> { var repo = selected(repos); if (repo != null) edit(repo); }),
                button("Delete repository", () -> {
                    var repo = selected(repos); if (repo != null && confirm("Remove this repository from the project?"))
                        app.call(this, () -> app.api.delete(path + "/" + id(repo)), n -> reload());
                }));
        getChildren().add(page("Repositories", "Connect frontend, backend, and other GitHub repositories.", actions, repos)); reload();
    }
    void reload() { app.call(repos, () -> app.api.get(path), n -> rows(repos, n)); }
    void edit(JsonNode repo) {
        var f = new Form(repo == null ? "Add repository" : "Edit repository");
        f.text("name", "Name", text(repo, "name"), true);
        f.text("repo_url", "GitHub URL", text(repo, "repo_url"), true);
        f.text("default_branch", "Default branch", repo == null ? "main" : text(repo, "default_branch"), true);
        f.show().ifPresent(d -> app.call(repos, () -> repo == null ? app.api.post(path, d) : app.api.put(path + "/" + id(repo), d), n -> reload()));
    }
}
