package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.function.Consumer;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class ProjectsPage extends VBox {
    public ProjectsPage(Main app) {
        var projects = table("Project", "name", "Status", "status", "Start", "start_date", "Deadline", "deadline");
        Runnable reload = () -> app.call(projects, () -> app.api.get("/projects"), n -> rows(projects, n));
        getChildren().add(page("Projects", "Create a workspace, join your team, and keep the work together.",
                card("Your projects", "Open a project to view its tasks, databases, pull requests and team messages.",
                bar(primary("New project", () -> edit(app, null, n -> reload.run())),
                button("Join with a code", () -> {
                    var f = new Form("Join project"); f.text("code", "Joining code", "", true);
                    f.show().ifPresent(d -> app.call(this, () -> app.api.post("/projects/join", d), n -> reload.run()));
                }), button("Open project", () -> {
                    var project = selected(projects); if (project != null) app.show(() -> new ProjectPage(app, project));
                }), button("Refresh", reload)), projects)));
        projects.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && projects.getSelectionModel().getSelectedItem() != null)
                app.show(() -> new ProjectPage(app, projects.getSelectionModel().getSelectedItem()));
        });
        reload.run();
    }
    static void edit(Main app, JsonNode project, Consumer<JsonNode> done) {
        var f = new Form(project == null ? "Create project" : "Edit project");
        f.text("name", "Name", text(project, "name"), true);
        f.area("description", "Description", text(project, "description"), false);
        f.choice("status", "Status", project == null ? "planned" : text(project, "status"), "planned", "active", "on_hold", "completed", "archived");
        f.date("start_date", "Start date", text(project, "start_date"));
        f.date("deadline", "Deadline", text(project, "deadline"));
        f.show().ifPresent(d -> app.call(null, () -> project == null ? app.api.post("/projects", d)
                : app.api.put("/projects/" + id(project), d), done));
    }
}
