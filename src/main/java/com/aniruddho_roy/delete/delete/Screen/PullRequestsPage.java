package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.layout.VBox;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class PullRequestsPage extends VBox {
    public PullRequestsPage(Main app, JsonNode project, JsonNode repo) {
        var pulls = table("Number", "number", "Pull request", "name", "Labels", "labels", "Status", "status");
        String path = "/projects/" + id(project) + "/repositories/" + id(repo) + "/pull-requests";
        Runnable refresh = () -> app.call(pulls, () -> app.api.get(path), n -> rows(pulls, n));
        getChildren().add(page(text(repo, "name") + " · Pull requests", "Review changes with AI before discussing them with your team.",
                bar(button("Back to project", () -> app.show(() -> new ProjectPage(app, project))), button("Refresh", refresh),
                button("Open on GitHub", () -> {
                    var pull = selected(pulls);
                    if (pull != null && text(pull, "url").startsWith("https://github.com/")) app.getHostServices().showDocument(text(pull, "url"));
                }), primary("Analyze selected PR", () -> {
                    var pull = selected(pulls); if (pull == null) return;
                    app.chooseModel(model -> app.call(this, () -> app.api.post(path + "/" + text(pull, "number") + "/analyze", data("llm_id", id(model))),
                            n -> { app.refreshCredits(); detail("PR analysis", text(n, "analysis")
                                    + (n.path("warnings").isEmpty() ? "" : "\n\nNotes: " + text(n, "warnings"))); }));
                })), pulls));
        refresh.run();
    }
}
