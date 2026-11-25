package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.additional.Constants.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class QueriesPage extends VBox {
    final Main app; final JsonNode project;
    final ComboBox<JsonNode> connections = choices(null, "name", false);
    final TextArea sql = new TextArea();
    final TableView<JsonNode> saved = table("Saved query", "name", "Description", "description", "Runs", "run_count");
    final TableView<JsonNode> runs = table("Executed", "executed_at", "Member", "executed_by_name", "Status", "status");
    final Label historyLabel = label("All query history", "heading");
    int offset;
    String historyFilter = "";
    public QueriesPage(Main app, JsonNode project) {
        this.app = app; this.project = project;
        connections.setPromptText("Choose a database");
        connections.valueProperty().addListener((o, old, selected) -> {
            offset = 0; historyFilter = ""; sql.clear(); saved.getItems().clear(); runs.getItems().clear(); loadData();
        });
        sql.setPromptText("SELECT, INSERT, UPDATE, or DELETE"); sql.setPrefRowCount(6); sql.setWrapText(true);
        saved.setPrefHeight(180); runs.setPrefHeight(200);
        saved.getSelectionModel().selectedItemProperty().addListener((o, old, query) -> {
            if (query != null) sql.setText(text(query, "sql_code"));
        });
        getChildren().add(page("Database & SQL", "Generate SQL, review it, then choose whether to execute it.",
                card("Database connection", "Select the database you want to work with.",
                bar(connections, button("Refresh", () -> loadConnections(null)),
                primary("Add database", () -> connectionForm(null)), button("Edit database", () -> {
                    var c = connection(); if (c != null && canManage(c)) connectionForm(c);
                }), button("Delete database", () -> {
                    var c = connection();
                    if (c != null && canManage(c) && confirm("Delete this connection setting?"))
                        app.call(this, () -> app.api.delete("/queries/connections/" + id(c)), n -> loadConnections(null));
                }), button("View schema", () -> {
                    var c = connection(); if (c != null) app.call(this, () -> app.api.get(base(c) + "/schema"), QueryResults::schema);
                }))),
                card("SQL workspace", "Generate a query or type your own, then review it before running.",
                sql, bar(primary("Generate SQL with AI", this::generate), button("Execute SQL", () -> execute(false)),
                button("Save as new query", () -> saveForm(null)))),
                card("Saved queries", "Keep frequently used queries ready to run.", saved,
                bar(button("Run saved query", () -> execute(true)), button("Update selected saved query", () -> {
                    var query = selected(saved); if (query != null && canManage(query)) saveForm(query);
                }), button("Delete saved query", () -> {
                    var query = selected(saved);
                    if (query != null && canManage(query) && confirm("Delete this saved query and all of its run history?"))
                        app.call(this, () -> app.api.delete("/queries/saved/" + id(query)), n -> loadData());
                }), button("History for selected query", () -> {
                    var query = selected(saved); if (query != null) { historyFilter = id(query); offset = 0; historyLabel.setText("History · " + text(query, "name")); loadRuns(); }
                }))),
                card(historyLabel, label("Managers see all member runs; other members see their own.", "muted"), runs,
                bar(button("View run result", () -> {
                    var run = selected(runs); if (run != null) QueryResults.show(run);
                }), button("View executed SQL", () -> {
                    var run = selected(runs); if (run != null) detail("Executed SQL", text(run, "sql_code"));
                }), button("All history", () -> { historyFilter = ""; offset = 0; historyLabel.setText("All query history"); loadRuns(); }),
                button("Older runs", () -> { if (runs.getItems().size() == PAGE_SIZE) { offset += PAGE_SIZE; loadRuns(); } }),
                button("Newer runs", () -> { offset = Math.max(0, offset - PAGE_SIZE); loadRuns(); })))));
        loadConnections(null);
    }
    String base(JsonNode connection) { return "/queries/connections/" + id(connection); }
    JsonNode connection() {
        var c = connections.getValue(); if (c == null) info("Select a database", "Add or select a database connection first."); return c;
    }
    boolean canManage(JsonNode row) {
        if (app.userId().equals(text(project, "owner_id")) || app.userId().equals(text(row, "created_by"))) return true;
        info("Read-only", "Only the creator or project manager can change this item."); return false;
    }
    void loadConnections(String select) {
        String wanted = select == null ? id(connections.getValue()) : select;
        app.call(connections, () -> app.api.get("/queries/connections?project_id=" + id(project)), n -> {
            connections.getItems().clear(); n.forEach(connections.getItems()::add);
            var match = connections.getItems().stream().filter(c -> id(c).equals(wanted)).findFirst();
            if (match.isPresent()) connections.setValue(match.get()); else connections.getSelectionModel().selectFirst();
        });
    }
    void loadData() {
        var c = connections.getValue(); if (c == null) return;
        String current = id(c);
        app.call(saved, () -> app.api.get(base(c) + "/saved"), n -> {
            if (id(connections.getValue()).equals(current)) rows(saved, n);
        });
        loadRuns();
    }
    void loadRuns() {
        var c = connections.getValue(); if (c == null) return;
        String current = id(c), filter = historyFilter; int page = offset;
        app.call(runs, () -> app.api.get(base(c) + "/runs?limit=" + PAGE_SIZE + "&offset=" + page
                + (filter.isEmpty() ? "" : "&saved_query_id=" + filter)), n -> {
            if (id(connections.getValue()).equals(current) && filter.equals(historyFilter) && offset == page) rows(runs, n);
        });
    }
    void connectionForm(JsonNode c) {
        var f = new Form(c == null ? "Add MySQL connection" : "Edit MySQL connection");
        f.note("Use a database host reachable from the backend server. "
                + "For the local Docker test database, use mysql_test:3306.");
        f.text("name", "Connection name", text(c, "name"), true);
        f.text("host", "Host", c == null ? DEFAULT_DATABASE_HOST : text(c, "host"), true)
                .setPromptText("Database hostname or IP address");
        f.number("port", "Port", c == null ? DEFAULT_DATABASE_PORT : c.path("port").asInt(), 1, 65535);
        f.text("database_name", "Database name", text(c, "database_name"), true);
        f.text("user_name", "Database user", text(c, "user_name"), true);
        f.password("password", c == null ? "Database password" : "New password (blank keeps current)", c != null);
        if (c != null) f.check("clear_password", "Clear stored password", false);
        f.show().ifPresent(d -> {
            d.put("database_type", "mysql");
            if (c == null) d.put("project_id", id(project));
            if (d.path("clear_password").asBoolean()) d.put("password", "");
            d.remove("clear_password");
            app.call(this, () -> c == null ? app.api.post("/queries/connections", d) : app.api.put(base(c), d), n -> loadConnections(id(n)));
        });
    }
    void generate() {
        var c = connection(); if (c == null) return;
        var f = new Form("Describe the SQL you need"); f.area("message", "Request", "", true);
        f.show().ifPresent(d -> app.chooseModel(model -> {
            d.put("llm_id", id(model)); String current = id(c);
            app.call(sql, () -> app.api.post(base(c) + "/generate", d), n -> {
                if (current.equals(id(connections.getValue()))) sql.setText(text(n, "sql_code"));
                app.refreshCredits();
            });
        }));
    }
    void execute(boolean useSaved) {
        var c = connection(); if (c == null) return;
        var query = useSaved ? selected(saved) : null;
        if (useSaved && query == null) return;
        String statement = useSaved ? text(query, "sql_code") : sql.getText();
        if (statement.isBlank()) { info("No SQL", "Enter or generate a query first."); return; }
        if (!confirm("Execute this query against " + text(c, "database_name") + "?")) return;
        app.call(this, () -> useSaved ? app.api.post("/queries/saved/" + id(query) + "/execute", null)
                : app.api.post(base(c) + "/execute", data("sql_code", statement)), n -> { loadData(); QueryResults.show(n); });
    }
    void saveForm(JsonNode query) {
        var c = connection(); if (c == null) return;
        if (sql.getText().isBlank()) { info("No SQL", "Enter or generate a query first."); return; }
        var f = new Form(query == null ? "Save query" : "Update saved query");
        f.text("name", "Name", text(query, "name"), true); f.area("description", "Description", text(query, "description"), false);
        f.area("sql_code", "SQL", sql.getText(), true);
        f.show().ifPresent(d -> app.call(this, () -> query == null ? app.api.post(base(c) + "/saved", d)
                : app.api.put("/queries/saved/" + id(query), d), n -> loadData()));
    }
}
