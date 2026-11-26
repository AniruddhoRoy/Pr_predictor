package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.api.DatabaseApi;
import com.aniruddho_roy.delete.delete.api.LlmApi;
import com.aniruddho_roy.delete.delete.ui.*;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import static com.aniruddho_roy.delete.delete.additional.Constants.*;

public class SQLWorkspace extends BaseScreen {
    private record Model(String id, String label) {
        @Override public String toString() { return label; }
    }

    private final DatabaseApi api = new DatabaseApi();
    private final String connectionId;
    private final ComboBox<Model> models = new ComboBox<>();
    private final TextField request = new TextField();
    private final TextArea sql = new TextArea();
    private final VBox output = new VBox(8);
    private final Label error = new Label();
    private String generatedSql;
    private String generatedModel;

    public SQLWorkspace(Navigator navigator, String projectId, String projectName, String connectionId, String connectionName) {
        super(navigator);
        this.connectionId = connectionId;
        ((Sidebar) getLeft()).setActive("Projects");
        Label title = new Label(connectionName + " · SQL workspace");
        title.setStyle("-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("text") + ";");
        ActionButton back = new ActionButton("Back to connections",
                () -> navigator.loadDatabaseConnectionsScreen(projectId, projectName), false);
        back.setId("sql-back");
        models.setId("sql-model");
        models.setPromptText("Choose an AI model");
        request.setId("sql-request");
        request.setPromptText("Describe the query you need");
        sql.setId("sql-editor");
        sql.setPromptText("Enter SQL or review a generated query");
        sql.setWrapText(true);
        sql.setPrefRowCount(4);
        ActionButton generate = new ActionButton("Generate SQL", this::generate, false);
        generate.setId("sql-generate");
        ActionButton execute = new ActionButton("Execute SQL", this::execute, true);
        execute.setId("sql-execute");
        ActionButton saved = new ActionButton("Saved queries & history",
                () -> navigator.loadSavedQueriesScreen(projectId, projectName, connectionId, connectionName), false);
        saved.setId("sql-saved");
        TextField queryName = new TextField();
        queryName.setId("sql-save-name");
        queryName.setPromptText("Query name");
        ActionButton save = new ActionButton("Save query", () -> {
            if (queryName.getText().isBlank() || sql.getText().isBlank()) {
                showError("Enter a query name and SQL.");
                return;
            }
            try {
                api.saveQuery(connectionId, queryName.getText().strip(), null, sql.getText().strip());
                navigator.loadSavedQueriesScreen(projectId, projectName, connectionId, connectionName);
            } catch (Exception failure) {
                showError(failure.getMessage());
            }
        }, false);
        save.setId("sql-save");
        output.setId("sql-result");
        error.setId("sql-error");
        error.setStyle("-fx-text-fill: " + COLORS.get("error") + ";");
        error.setWrapText(true);
        error.managedProperty().bind(error.visibleProperty());
        error.setVisible(false);
        Card editor = new Card();
        editor.getChildren().addAll(request, new HBox(8, models, generate), sql, execute, new HBox(8, queryName, save), output);
        VBox page = new VBox(16, new HBox(8, back, saved), title, error, editor);
        page.setPadding(new Insets(28));
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: " + COLORS.get("background") + ";");
        setCenter(scroll);
        try {
            for (JsonNode llm : new LlmApi().listModels()) {
                if (!llm.path("is_active").asBoolean()) continue;
                String cost = llm.path("is_shared").asBoolean() ? SHARED_MODEL_CREDIT_COST + " credits" : "free";
                models.getItems().add(new Model(llm.path("id").asText(), llm.path("name").asText() + " (" + cost + ")"));
            }
        } catch (Exception failure) {
            showError(failure.getMessage());
        }
    }

    private void generate() {
        Model model = models.getValue();
        String prompt = request.getText().trim();
        if (model == null || prompt.isEmpty()) {
            showError("Choose a model and describe the query.");
            return;
        }
        try {
            JsonNode result = api.generateSql(connectionId, model.id(), prompt);
            generatedSql = result.required("sql_code").asText();
            generatedModel = model.id();
            sql.setText(generatedSql);
            output.getChildren().clear();
            error.setVisible(false);
        } catch (Exception failure) {
            showError(failure.getMessage());
        }
    }

    private void execute() {
        String query = sql.getText().trim();
        if (query.isEmpty()) {
            showError("Enter a SQL query first.");
            return;
        }
        output.getChildren().clear();
        try {
            JsonNode run = api.executeSql(connectionId, query, query.equals(generatedSql) ? generatedModel : null);
            if (!"succeeded".equals(run.path("status").asText())) {
                showError(run.path("error_message").asText("Query failed."));
                return;
            }
            showResult(output, run.required("result_json"));
            error.setVisible(false);
        } catch (Exception failure) {
            showError(failure.getMessage());
        }
    }

    static void showResult(VBox output, JsonNode result) {
        JsonNode columns = result.path("columns");
        if (columns.isEmpty()) {
            output.getChildren().add(new Label("Rows affected: " + result.path("affected_rows").asInt()));
            return;
        }
        TableView<JsonNode> table = new TableView<>();
        for (int i = 0; i < columns.size(); i++) {
            int index = i;
            TableColumn<JsonNode, String> column = new TableColumn<>(columns.get(i).asText());
            column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().path(index).asText("NULL")));
            table.getColumns().add(column);
        }
        result.path("rows").forEach(table.getItems()::add);
        table.setPrefHeight(200);
        output.getChildren().addAll(new Label("Rows returned: " + table.getItems().size()
                + (result.path("truncated").asBoolean() ? " (result truncated)" : "")), table);
    }

    private void showError(String reason) {
        error.setText(reason == null || reason.isBlank() ? "SQL request failed." : reason);
        error.setVisible(true);
    }
}
