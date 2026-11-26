package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.api.LlmApi;
import com.aniruddho_roy.delete.delete.ui.*;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import static com.aniruddho_roy.delete.delete.additional.Constants.*;

public class AIModels extends BaseScreen {
    private final LlmApi api = new LlmApi();
    private final VBox owned = new VBox(14);
    private final VBox system = new VBox(14);
    private final VBox body = new VBox(16);
    private final Label status = new Label();
    private final ActionButton add = new ActionButton("Add model", () -> showModelForm(null), true);
    private final ActionButton refresh = new ActionButton("Refresh", this::load, false);
    private final Card myModels = section("My models", "Your personal models use no AI credits.", owned);
    private final Card sharedModels = section("System models",
            "SQL generation and pull request analysis cost " + SHARED_MODEL_CREDIT_COST + " credits per request.", system);

    public AIModels(Navigator navigator) {
        super(navigator);
        add.setId("models-add");
        refresh.setId("models-refresh");
        status.setId("models-status");
        status.setStyle("-fx-text-fill: " + COLORS.get("error") + ";");
        owned.setId("models-owned");
        system.setId("models-system");
        status.setWrapText(true);
        status.managedProperty().bind(status.visibleProperty());

        Label title = heading("AI models", 28);
        title.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(title, Priority.ALWAYS);
        HBox header = new HBox(10, title, refresh, add);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox page = new VBox(16, header, status, body);
        page.setPadding(new Insets(28));
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background: " + COLORS.get("background") + ";");
        setCenter(scroll);
        load();
    }

    private static Label heading(String text, int size) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: bold; -fx-font-size: " + size + "; -fx-text-fill: " + COLORS.get("text") + ";");
        return label;
    }

    private static Card section(String title, String description, VBox rows) {
        Label subtitle = new Label(description);
        subtitle.setWrapText(true);
        subtitle.setStyle("-fx-text-fill: " + COLORS.get("muted") + ";");
        Card card = new Card();
        card.getChildren().addAll(new VBox(4, heading(title, 17), subtitle), rows);
        return card;
    }

    private void showError(String reason) {
        status.setText(reason == null || reason.isBlank() ? "Request failed." : reason);
        status.setVisible(true);
    }

    private void showList() {
        body.getChildren().setAll(myModels, sharedModels);
        add.setDisable(false);
        refresh.setDisable(false);
        status.setVisible(false);
    }

    private void load() {
        showList();
        try {
            JsonNode models = api.listModels();
            owned.getChildren().clear();
            system.getChildren().clear();
            for (JsonNode model : models) {
                String name = model.path("name").asText();
                String provider = model.path("model").asText();
                if (model.hasNonNull("owner_id")) {
                    owned.getChildren().add(ownedRow(model, name, provider));
                } else {
                    system.getChildren().add(new InfoRow("AI", name, provider, null));
                }
            }
            if (owned.getChildren().isEmpty()) owned.getChildren().add(new Label("You haven't added any models."));
            if (system.getChildren().isEmpty()) system.getChildren().add(new Label("No system models are available."));
        } catch (Exception error) {
            showError(error.getMessage());
        }
    }

    private InfoRow ownedRow(JsonNode model, String name, String provider) {
        String state = model.path("is_active").asBoolean() ? "Active" : "Inactive";
        HBox actions = new HBox(8,
                new ActionButton("View details", () -> showDetails(model), false),
                new ActionButton("Edit", () -> showModelForm(model), false),
                new ActionButton("Delete", () -> delete(model), false));
        return new InfoRow("AI", name, provider + "  ·  " + state, actions);
    }

    private void showDetails(JsonNode model) {
        String settings = "Provider model ID: " + model.path("model").asText()
                + "\nStatus: " + (model.path("is_active").asBoolean() ? "Active" : "Inactive")
                + "\nServer URL: " + model.path("server_url").asText()
                + "\nRecord ID: " + model.path("id").asText() + "\nOwner ID: " + model.path("owner_id").asText()
                + "\nShared: " + (model.path("is_shared").asBoolean() ? "Yes" : "No")
                + "\nCreated: " + model.path("created_at").asText() + "\nUpdated: " + model.path("updated_at").asText();

        Alert details = new Alert(Alert.AlertType.NONE, settings, ButtonType.CLOSE);
        details.initOwner(getScene().getWindow());
        details.setTitle("Model details");
        details.setHeaderText(model.path("name").asText());
        details.getDialogPane().setPrefWidth(500);
        details.showAndWait();
    }

    private void showModelForm(JsonNode existing) {
        boolean editing = existing != null;
        FormField name = new FormField("Display name (optional)");
        FormField provider = new FormField("Provider model ID");
        FormField url = new FormField("Server URL");
        FormField key = new FormField(editing ? "New API key (leave blank to keep current)" : "API key (optional)", true);
        CheckBox clear = new CheckBox("Clear stored API key");
        CheckBox active = new CheckBox("Active");
        name.setId("model-name");
        provider.setId("model-id");
        url.setId("model-url");
        key.setId("model-key");
        clear.setId("model-clear-key");
        active.setId("model-active");
        active.setSelected(!editing || existing.path("is_active").asBoolean());
        Card form = new Card();
        form.getChildren().addAll(heading(editing ? "Edit model" : "Add model", 17), name, provider, url, key);
        if (editing) {
            name.setText(existing.path("name").asText());
            provider.setText(existing.path("model").asText());
            url.setText(existing.path("server_url").asText());
            key.disableProperty().bind(clear.selectedProperty());
            form.getChildren().add(clear);
        }

        ActionButton save = new ActionButton("Save model", () -> {
            String apiKey = key.getText();
            if (editing && apiKey.isEmpty()) apiKey = null;
            if (clear.isSelected()) apiKey = "";

            saveModel(existing, name.getText().trim(), provider.getText().trim(),
                    url.getText().trim(), apiKey, active.isSelected());
        }, true);
        ActionButton cancel = new ActionButton("Cancel", this::showList, false);
        save.setId("model-save");
        cancel.setId("model-cancel");
        form.getChildren().addAll(active, new HBox(8, save, cancel));
        body.getChildren().setAll(form);
        add.setDisable(true);
        refresh.setDisable(true);
        status.setVisible(false);
    }

    private void saveModel(JsonNode existing, String name, String modelId, String serverUrl,
                           String apiKey, boolean active) {
        if (modelId.isEmpty() || serverUrl.isEmpty()) {
            showError("Enter the provider model ID and server URL.");
            return;
        }
        try {
            if (existing == null) {
                api.createModel(name, modelId, serverUrl, apiKey, active);
            } else {
                api.updateModel(existing.path("id").asText(), name.isEmpty() ? null : name,
                        modelId, serverUrl, apiKey, active);
            }
            navigator.loadAIModelsScreen();
        } catch (Exception error) {
            showError(error.getMessage());
        }
    }

    private void delete(JsonNode model) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.initOwner(getScene().getWindow());
        confirm.setTitle("Delete model");
        confirm.setHeaderText("Delete " + model.path("name").asText() + "?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        try {
            api.deleteModel(model.path("id").asText());
            navigator.loadAIModelsScreen();
        } catch (Exception error) {
            showError(error.getMessage());
        }
    }
}
