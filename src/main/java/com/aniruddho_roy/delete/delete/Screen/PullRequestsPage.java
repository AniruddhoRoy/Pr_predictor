package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.additional.Constants.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class PullRequestsPage extends VBox {
    final Main app;
    final String path;
    final TableView<JsonNode> pulls = table("Number", "number", "Pull request", "name", "Labels", "labels", "Status", "status");
    final Label pageLabel = label("", "muted");
    int pageNumber = 1;
    final Button newer = button("Newer", () -> load(pageNumber - 1));
    final Button older = button("Older", () -> load(pageNumber + 1));

    public PullRequestsPage(Main app, JsonNode project, JsonNode repo) {
        this.app = app;
        path = "/projects/" + id(project) + "/repositories/" + id(repo) + "/pull-requests";
        newer.setDisable(true); older.setDisable(true);
        getChildren().add(page(text(repo, "name") + " · Pull requests", "Open, closed, and merged requests, newest first.",
                bar(button("Back to project", () -> app.show(() -> new ProjectPage(app, project))), button("Refresh", () -> load(1)),
                button("Open on GitHub", () -> {
                    var pull = selected(pulls);
                    if (pull != null && text(pull, "url").startsWith("https://github.com/")) app.getHostServices().showDocument(text(pull, "url"));
                }), primary("Analyze selected PR", () -> {
                    var pull = selected(pulls); if (pull == null) return;
                    app.chooseModel(model -> app.call(this, () -> app.api.post(path + "/" + text(pull, "number") + "/analyze", data("llm_id", id(model))),
                            n -> { app.refreshCredits(); detail("PR analysis", text(n, "analysis")
                                    + (n.path("warnings").isEmpty() ? "" : "\n\nNotes: " + text(n, "warnings"))); }));
                })), pulls, bar(newer, older, pageLabel)));
        load(1);
    }

    void load(int requestedPage) {
        if (requestedPage < 1 || pulls.isDisabled()) return;
        app.call(pulls, () -> app.api.get(path + "?page=" + requestedPage + "&limit=" + PAGE_SIZE), n -> {
            pageNumber = requestedPage;
            rows(pulls, n);
            pageLabel.setText("Page " + pageNumber + " · " + n.size() + " pull requests");
            newer.setDisable(pageNumber == 1);
            older.setDisable(n.size() < PAGE_SIZE);
        });
    }
}
