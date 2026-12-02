package com.aniruddho_roy.delete.delete.Screen.Adminscreen;

import com.aniruddho_roy.delete.delete.api.LlmApi;
import com.aniruddho_roy.delete.delete.ui.ActionButton;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.control.*;

class SharedModels extends AdminSection {
    private final LlmApi models = new LlmApi();
    private final String myId;

    SharedModels(String myId) {
        super("Shared Models");
        this.myId = myId;
        actions.getChildren().add(new ActionButton("Create", () -> edit(NEW), true));
    }

    void list() throws Exception {
        for (JsonNode model : models.listModels()) {
            String name = model.path("name").asText() + " · " + model.path("model").asText();
            if (myId.equals(model.path("owner_id").asText())) {
                row(name + (model.path("is_active").asBoolean() ? " · Active" : " · Inactive"),
                        new ActionButton("Edit", () -> edit(model), false),
                        deleteButton(name, () -> models.deleteModel(model.required("id").asText())));
            } else {
                row(name);
            }
        }
    }

    private void edit(JsonNode model) {
        startForm();
        TextField name = field("Display name (optional)", model.path("name").asText());
        TextField provider = field("Provider model ID", model.path("model").asText());
        TextField url = field("Server URL", model.path("server_url").asText());
        PasswordField key = new PasswordField();
        body.getChildren().addAll(new Label(model == NEW ? "API key (optional)" : "New API key (leave blank to keep current)"), key);
        CheckBox clear = new CheckBox("Clear stored API key");
        if (model != NEW) {
            body.getChildren().add(clear);
            key.disableProperty().bind(clear.selectedProperty());
        }
        CheckBox active = check("Active", model.path("is_active").asBoolean(true));
        formButtons(() -> {
            String display = name.getText().trim();
            String modelId = provider.getText().trim();
            String server = url.getText().trim();
            if (model == NEW) {
                models.createModel(display, modelId, server, key.getText(), active.isSelected());
            } else {
                String apiKey = key.getText().isEmpty() ? null : key.getText();
                if (clear.isSelected()) apiKey = "";
                models.updateModel(model.required("id").asText(), display.isEmpty() ? null : display,
                        modelId, server, apiKey, active.isSelected());
            }
        });
    }
}
