package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.additional.Constants.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class TasksPage extends VBox {
    final Main app;
    final JsonNode project;
    final boolean manager;
    final TableView<JsonNode> tasks = table("Task", "title", "Status", "status", "Priority", "priority", "Assigned to", "assignee_name", "Repository", "repo_name");
    JsonNode members = JSON.createArrayNode(), repositories = JSON.createArrayNode();
    final ComboBox<String> status = new ComboBox<>();
    int offset;
    public TasksPage(Main app, JsonNode project) {
        this.app = app; this.project = project;
        manager = project == null || text(project, "owner_id").equals(app.userId());
        status.getItems().addAll("all", "todo", "in_progress", "blocked", "done", "cancelled"); status.setValue("all");
        status.setOnAction(e -> { offset = 0; reload(); });
        var actions = bar(button("Refresh", this::reload), status, button("Read task", () -> {
            var task = selected(tasks);
            if (task != null) detail(text(task, "title"), text(task, "description") + "\n\nStatus: " + text(task, "status")
                    + "\nPriority: " + text(task, "priority") + "\nCompleted: " + text(task, "completed_at"));
        }));
        if (manager) actions.getChildren().addAll(primary("New task", () -> edit(null)), button("Edit task", () -> {
            var task = selected(tasks); if (task != null) edit(task);
        }), button("Delete task", () -> {
            var task = selected(tasks);
            if (task != null && confirm("Delete " + text(task, "title") + "?"))
                app.call(this, () -> app.api.delete("/task/" + id(task)), n -> reload());
        }));
        getChildren().add(page(project == null ? "My private tasks" : "Project tasks",
                project == null ? "Only you can view and manage these tasks." : "Members can view tasks. The project manager manages them.",
                card("Task list", "Filter by status or select a task to view its details.",
                actions, tasks, bar(button("Previous", () -> { offset = Math.max(0, offset - PAGE_SIZE); reload(); }),
                button("Next", () -> { if (tasks.getItems().size() == PAGE_SIZE) { offset += PAGE_SIZE; reload(); } })))));
        reload();
    }
    void reload() {
        String path = "/task?limit=" + PAGE_SIZE + "&offset=" + offset
                + (project == null ? "" : "&project_id=" + id(project))
                + (status.getValue().equals("all") ? "" : "&status=" + status.getValue());
        app.call(tasks, () -> data("tasks", app.api.get(path),
                "members", project == null ? JSON.createArrayNode() : app.api.get("/projects/" + id(project) + "/members"),
                "repos", project == null ? JSON.createArrayNode() : app.api.get("/projects/" + id(project) + "/repositories")), n -> {
            members = JSON.createArrayNode();
            for (var member : n.path("members")) ((com.fasterxml.jackson.databind.node.ArrayNode) members)
                    .add(data("id", text(member, "user_id"), "full_name", text(member, "full_name")));
            repositories = n.path("repos");
            for (var task : n.path("tasks")) {
                var row = (ObjectNode) task;
                row.put("assignee_name", project == null ? "You" : "Unassigned");
                row.put("repo_name", "");
                for (var member : members) if (id(member).equals(text(task, "assignee_id"))) row.put("assignee_name", text(member, "full_name"));
                for (var repo : repositories) if (id(repo).equals(text(task, "repo_id"))) row.put("repo_name", text(repo, "name"));
            }
            rows(tasks, n.path("tasks"));
        });
    }
    void edit(JsonNode task) {
        var f = new Form(task == null ? "New task" : "Edit task");
        f.text("title", "Title", text(task, "title"), true);
        f.area("description", "Description", text(task, "description"), false);
        f.choice("status", "Status", task == null ? "todo" : text(task, "status"), "todo", "in_progress", "blocked", "done", "cancelled");
        f.choice("priority", "Priority", task == null ? "medium" : text(task, "priority"), "low", "medium", "high", "urgent");
        if (project != null) {
            f.choice("assignee_id", "Assigned member", members, "full_name", text(task, "assignee_id"), true);
            f.choice("repo_id", "Repository", repositories, "name", text(task, "repo_id"), true);
        }
        f.show().ifPresent(d -> {
            if (project != null && task == null) d.put("project_id", id(project));
            app.call(this, () -> task == null ? app.api.post("/task", d) : app.api.put("/task/" + id(task), d), n -> reload());
        });
    }
}
