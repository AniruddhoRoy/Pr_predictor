package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.api.AuthApi;
import com.aniruddho_roy.delete.delete.api.DatabaseApi;
import com.aniruddho_roy.delete.delete.api.ProjectApi;
import com.aniruddho_roy.delete.delete.ui.*;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import static com.aniruddho_roy.delete.delete.additional.Constants.*;

public class DatabaseConnections extends BaseScreen {
    private final DatabaseApi api = new DatabaseApi();
    private final String projectId;
    private final String projectName;
    private final VBox content = new VBox(12);
    private final VBox rows = new VBox(14);
    private final Card list = new Card();
    private final Label error = new Label();

    public DatabaseConnections(Navigator navigator, String projectId, String projectName) {
        super(navigator);
        this.projectId = projectId;
        this.projectName = projectName;
        ((Sidebar) getLeft()).setActive("Projects");
        Label title = new Label(projectName + " · Database connections");
        title.setStyle("-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("text") + ";");
        ActionButton back = new ActionButton("Back to project", () -> navigator.loadProjectDetailsScreen(projectId), false);
        ActionButton add = new ActionButton("Add connection", () -> form(null), true);
        ActionButton refresh = new ActionButton("Refresh", this::load, false);
        back.setId("db-back");
        add.setId("db-add");
        refresh.setId("db-refresh");
        rows.setId("db-list");
        error.setId("db-error");
        error.setWrapText(true);
        error.setStyle("-fx-text-fill: " + COLORS.get("error") + ";");
        error.managedProperty().bind(error.visibleProperty());
        error.setVisible(false);
        list.getChildren().addAll(new HBox(8, add, refresh), rows);
        content.getChildren().add(list);
        VBox page = new VBox(16, back, title, error, content);
        page.setPadding(new Insets(28));
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: " + COLORS.get("background") + ";");
        setCenter(scroll);
        load();
    }

    private void load() {
        try {
            String me = new AuthApi().getProfile().required("id").asText();
            boolean manager = me.equals(new ProjectApi().getProject(projectId).required("owner_id").asText());
            JsonNode connections = api.listConnections(projectId);
            rows.getChildren().clear();
            for (JsonNode connection : connections) {
                String id = connection.path("id").asText();
                String name = connection.path("name").asText();
                HBox actions = new HBox(8, new ActionButton("View schema", () -> showSchema(id, name), false),
                        new ActionButton("SQL workspace", () -> navigator.loadSQLWorkspaceScreen(projectId, projectName, id, name), false));
                if (manager || me.equals(connection.path("created_by").asText())) {
                    actions.getChildren().addAll(new ActionButton("Edit", () -> form(connection), false),
                            new ActionButton("Delete", () -> delete(connection), false));
                }
                String location = connection.path("host").asText() + ":" + connection.path("port").asText()
                        + " / " + connection.path("database_name").asText();
                rows.getChildren().add(new InfoRow("DB", name, location, actions));
            }
            if (connections.isEmpty()) rows.getChildren().add(new Label("No database connections yet."));
            error.setVisible(false);
        } catch (Exception problem) {
            showError(problem.getMessage());
        }
    }

    private void form(JsonNode connection) {
        boolean editing = connection != null;
        FormField name = field("Connection name", "db-name", connection, "name");
        FormField host = field("MySQL host", "db-host", connection, "host");
        FormField port = field("Port", "db-port", connection, "port");
        if (!editing) port.setText(String.valueOf(DEFAULT_DATABASE_PORT));
        FormField database = field("Database name", "db-database", connection, "database_name");
        FormField user = field("Database user", "db-user", connection, "user_name");
        FormField password = new FormField(editing ? "New password (blank keeps current)" : "Password", true);
        CheckBox clear = new CheckBox("Clear stored password");
        password.setId("db-password");
        clear.setId("db-clear-password");
        Card form = new Card();
        form.getChildren().addAll(new Label(editing ? "Edit MySQL connection" : "Add MySQL connection"),
                name, host, port, database, user, password);
        if (editing) {
            password.disableProperty().bind(clear.selectedProperty());
            form.getChildren().add(clear);
        }
        ActionButton save = new ActionButton("Save", () -> {
            String secret = password.getText();
            if (editing && secret.isEmpty()) secret = null;
            if (clear.isSelected()) secret = "";
            save(connection, name.getText().trim(), host.getText().trim(), port.getText().trim(),
                    database.getText().trim(), user.getText().trim(), secret);
        }, true);
        ActionButton cancel = new ActionButton("Cancel", this::showList, false);
        save.setId("db-save");
        cancel.setId("db-cancel");
        form.getChildren().add(new HBox(8, save, cancel));
        error.setVisible(false);
        content.getChildren().setAll(form);
    }

    private FormField field(String label, String id, JsonNode data, String key) {
        FormField field = new FormField(label);
        field.setId(id);
        if (data != null) field.setText(data.path(key).asText());
        return field;
    }

    private void save(JsonNode existing, String name, String host, String portText, String database, String user, String password) {
        try {
            int port = Integer.parseInt(portText);
            if (port < 1 || port > 65535) {
                showError("Enter a port from 1 to 65535.");
                return;
            }
            if (existing == null) api.createConnection(projectId, name, host, port, database, user, password);
            else api.updateConnection(existing.path("id").asText(), name, host, port, database, user, password);
            navigator.loadDatabaseConnectionsScreen(projectId, projectName);
        } catch (NumberFormatException invalidPort) {
            showError("Enter a port from 1 to 65535.");
        } catch (Exception problem) {
            showError(problem.getMessage());
        }
    }

    private void showSchema(String id, String name) {
        try {
            JsonNode schema = api.getSchema(id);
            StringBuilder text = new StringBuilder();
            String currentTable = "";
            for (JsonNode column : schema.path("columns")) {
                String table = column.path("table_name").asText();
                if (!table.equals(currentTable)) {
                    if (!text.isEmpty()) text.append("\n");
                    text.append(table).append("\n");
                    currentTable = table;
                }
                text.append("    ").append(column.path("column_name").asText()).append("    ")
                        .append(column.path("column_type").asText()).append("    ")
                        .append(column.path("column_key").asText("")).append("\n");
            }
            if (text.isEmpty()) text.append("No tables found.\n");
            if (!schema.path("foreign_keys").isEmpty()) text.append("\nForeign keys\n");
            for (JsonNode key : schema.path("foreign_keys")) {
                text.append(key.path("table_name").asText()).append(".").append(key.path("column_name").asText())
                        .append(" → ").append(key.path("referenced_table").asText()).append(".")
                        .append(key.path("referenced_column").asText()).append("\n");
            }
            TextArea schemaText = new TextArea(text.toString());
            schemaText.setId("db-schema-text");
            schemaText.setEditable(false);
            schemaText.setPrefRowCount(16);
            Card schemaCard = new Card();
            schemaCard.getChildren().addAll(new Label(name + " · " + schema.path("database").asText()),
                    schemaText, new ActionButton("Back to connections", this::showList, false));
            error.setVisible(false);
            content.getChildren().setAll(schemaCard);
        } catch (Exception problem) {
            showError(problem.getMessage());
        }
    }

    private void showList() {
        content.getChildren().setAll(list);
        error.setVisible(false);
    }

    private void delete(JsonNode connection) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.initOwner(getScene().getWindow());
        confirm.setHeaderText("Delete " + connection.path("name").asText() + "?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        try {
            api.deleteConnection(connection.path("id").asText());
            navigator.loadDatabaseConnectionsScreen(projectId, projectName);
        } catch (Exception problem) {
            showError(problem.getMessage());
        }
    }

    private void showError(String reason) {
        error.setText(reason == null || reason.isBlank() ? "Database request failed." : reason);
        error.setVisible(true);
    }
}
