package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.additional.Constants.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class ModelsPage extends VBox {
    final Main app;
    final TableView<JsonNode> models = table("Name", "name", "Model name", "model", "API server", "server_url", "Status", "is_active", "Added", "created_at");
    final TableView<JsonNode> systemModels = table("Name", "name", "Usage cost", "cost", "Availability", "availability");

    public ModelsPage(Main app) {
        this.app = app;
        models.setPrefHeight(220); systemModels.setPrefHeight(130);
        models.setPlaceholder(label("Add a model to use your own provider for PR analysis and SQL.", "muted"));
        systemModels.setPlaceholder(label("No system models are currently available.", "muted"));
        getChildren().add(page("AI models", "Manage models for PR analysis and SQL generation.",
                card("Your models", "You control these connections. API keys can be replaced when editing.",
                        bar(primary("Add my model", () -> edit(null)), button("Edit my model", () -> {
                            var model = selected(models); if (model != null) edit(model);
                        }), button("Model details", () -> {
                            var model = selected(models);
                            if (model != null) detail(modelName(model), "Name: " + modelName(model)
                                    + "\nModel name: " + text(model, "model")
                                    + "\nAPI server: " + text(model, "server_url")
                                    + "\nStatus: " + (model.path("is_active").asBoolean() ? "Active" : "Inactive")
                                    + "\nAdded: " + when(text(model, "created_at"))
                                    + "\nUpdated: " + when(text(model, "updated_at")));
                        }), button("Delete my model", () -> {
                            var model = selected(models);
                            if (model != null && confirm("Delete this model?"))
                                app.call(models, () -> app.api.delete("/llms/" + id(model)), n -> reload());
                        }), button("Refresh", this::reload)), models),
                card("System models", "Available to everyone. Each PR analysis or SQL generation uses " + SHARED_MODEL_CREDIT_COST + " credits.",
                        systemModels)));
        reload();
    }
    void edit(JsonNode model) {
        var f = new Form(model == null ? "Add model" : "Edit model");
        f.text("name", "Name", modelName(model), true).setPromptText("My Gemini model");
        f.text("model", "Model name", text(model, "model"), true).setPromptText("gemini-3.5-flash-lite");
        f.note("Name is your display name. Model name must match the provider's exact model identifier.");
        f.text("server_url", "API base URL", text(model, "server_url"), true);
        f.password("api_key", model == null ? "API key (optional)" : "New API key (blank keeps current)", model != null);
        f.check("is_active", "Active", model == null || model.path("is_active").asBoolean());
        f.show().ifPresent(d -> app.call(models, () -> model == null ? app.api.post("/llms", d)
                : app.api.put("/llms/" + id(model), d), n -> reload()));
    }
    void reload() {
        app.call(models, () -> app.api.get("/llms"), result -> {
            var own = JSON.createArrayNode(); var shared = JSON.createArrayNode();
            result.forEach(model -> {
                if (text(model, "owner_id").equals(app.userId())) own.add(model);
                else if (model.path("is_shared").asBoolean()) shared.add(data("id", id(model), "name", modelName(model),
                        "cost", SHARED_MODEL_CREDIT_COST + " credits / request", "availability", "Available"));
            });
            rows(models, own); rows(systemModels, shared);
        });
    }
}
