package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.control.TableView;
import javafx.scene.layout.*;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class ModelsPage extends VBox {
    final Main app;
    final TableView<JsonNode> models = table("Model", "model", "Server", "server_url", "Shared", "is_shared", "Active", "is_active");
    public ModelsPage(Main app) {
        this.app = app;
        getChildren().add(page("AI models", "Use a shared model, or connect your own OpenAI-compatible model.",
                bar(primary("Add my model", () -> edit(null)), button("Edit my model", () -> {
                    var model = selected(models); if (owned(model)) edit(model);
                }), button("Delete my model", () -> {
                    var model = selected(models);
                    if (owned(model) && confirm("Delete this model?"))
                        app.call(this, () -> app.api.delete("/llms/" + id(model)), n -> reload());
                }), button("Use selected model", () -> {
                    var model = selected(models); if (model == null) return;
                    if (!model.path("is_active").asBoolean()) { info("Inactive model", "Activate your model before using it."); return; }
                    var f = new Form("Use " + text(model, "model") + (model.path("is_shared").asBoolean() ? " · 3 credits" : " · 0 app credits"));
                    f.area("message", "Message", "", true);
                    f.show().ifPresent(d -> app.call(this, () -> app.api.post("/llms/" + id(model) + "/use", d),
                            n -> { app.refreshCredits(); detail("Model response", text(n, "content")); }));
                }), button("Refresh", this::reload)), models));
        VBox.setVgrow(models, Priority.ALWAYS); reload();
    }
    boolean owned(JsonNode model) {
        if (model == null) return false;
        if (!text(model, "owner_id").equals(app.userId())) {
            info("Shared model", "Only the model owner can change it."); return false;
        }
        return true;
    }
    void edit(JsonNode model) {
        var f = new Form(model == null ? "Add model" : "Edit model");
        f.text("model", "Model name", text(model, "model"), true);
        f.text("server_url", "API base URL", text(model, "server_url"), true);
        f.password("api_key", model == null ? "API key (optional)" : "New API key (blank keeps current)", model != null);
        f.check("is_active", "Active", model == null || model.path("is_active").asBoolean());
        f.show().ifPresent(d -> app.call(this, () -> model == null ? app.api.post("/llms", d)
                : app.api.put("/llms/" + id(model), d), n -> reload()));
    }
    void reload() { app.call(models, () -> app.api.get("/llms"), n -> rows(models, n)); }
}
