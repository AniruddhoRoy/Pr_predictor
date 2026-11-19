package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.additional.Constants.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class AccountPage extends VBox {
    final Main app;
    final GridPane stats = new GridPane();
    final Label projects = value("total-projects"), credits = value("credits"), models = value("models"),
            queries = value("queries"), saved = value("saved"), analyses = value("analyses");
    final Label queryDetail = label("Across your projects", "stat-caption");
    JsonNode summary;

    public AccountPage(Main app) {
        this.app = app;
        var identity = new VBox(3, label(text(app.user, "full_name"), "heading"), label(text(app.user, "email"), "muted"));
        var space = new Region(); HBox.setHgrow(space, Priority.ALWAYS);
        var profile = new HBox(14, avatar(text(app.user, "full_name")), identity, space,
                bar(button("Edit profile", this::editProfile), button("Change password", this::changePassword)));
        profile.setAlignment(Pos.CENTER_LEFT);
        stats.setHgap(14); stats.setVgap(14);
        for (int i = 0; i < 3; i++) {
            var column = new ColumnConstraints(); column.setPercentWidth(100.0 / 3);
            column.setHgrow(Priority.ALWAYS); column.setMinWidth(0); stats.getColumnConstraints().add(column);
        }
        stats.add(stat("PROJECTS", projects, label("Owned or joined", "stat-caption")), 0, 0);
        stats.add(stat("AI CREDITS", credits, label("Available for system AI", "stat-caption")), 1, 0);
        stats.add(stat("YOUR MODELS", models, label("Models you have added", "stat-caption")), 2, 0);
        stats.add(stat("SQL RUNS", queries, queryDetail), 0, 1);
        stats.add(stat("SAVED QUERIES", saved, label("Ready to reuse", "stat-caption")), 1, 1);
        stats.add(stat("PR ANALYSES", analyses, label("Tracked successful reviews", "stat-caption")), 2, 1);
        var warningText = label("Your balance is below " + SHARED_MODEL_CREDIT_COST
                + " credits. Add credits to use a system model, or choose your own model.", "warning-text");
        HBox.setHgrow(warningText, Priority.ALWAYS);
        var warning = new HBox(16, warningText, button("Add credits", () -> app.navigate("Credits & plans", () -> new CreditsPage(app))));
        warning.setAlignment(Pos.CENTER_LEFT); warning.getStyleClass().add("warning-banner");
        warning.visibleProperty().bind(app.creditBalance.greaterThanOrEqualTo(0).and(app.creditBalance.lessThan(SHARED_MODEL_CREDIT_COST)));
        warning.managedProperty().bind(warning.visibleProperty());
        getChildren().add(page("My account", "Your profile and activity across your projects.",
                card(profile), bar(label("Your workspace at a glance", "heading"), button("Refresh summary", this::reload)),
                warning, stats, label("SQL totals show your own recorded runs. PR totals count successful analyses recorded since tracking began.", "caption")));
        reload();
    }
    static Label value(String id) {
        var label = label("—", "stat-value"); label.setId("stat-" + id); return label;
    }
    static VBox stat(String name, Label count, Label note) {
        var card = card(label(name, "eyebrow"), count, note); card.setMinWidth(0); return card;
    }
    void reload() {
        app.call(stats, () -> app.api.get("/user/me/summary"), n -> {
            summary = n;
            projects.setText(n.path("total_projects").asText()); credits.setText(n.path("credits").asText());
            models.setText(n.path("owned_models").asText()); queries.setText(n.path("query_runs").asText());
            saved.setText(n.path("saved_queries").asText()); analyses.setText(n.path("pr_analyses").asText());
            queryDetail.setText(n.path("successful_queries").asText() + " successful · across projects");
            app.setCredits(n.path("credits").asLong());
        });
    }
    void editProfile() {
        var f = new Form("Edit profile");
        f.text("full_name", "Full name", text(app.user, "full_name"), true);
        f.text("email", "Email", text(app.user, "email"), true);
        f.show().ifPresent(d -> app.call(this, () -> app.api.put("/auth/me", d), n -> { app.user = n; app.home(); }));
    }
    void changePassword() {
        var f = new Form("Change password");
        f.password("current_password", "Current password", false);
        f.password("new_password", "New password (at least 8 characters)", false);
        f.show().ifPresent(d -> app.call(this, () -> app.api.post("/auth/change-password", d),
                n -> info("Password updated", "Use the new password the next time you sign in.")));
    }
}
