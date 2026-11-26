package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.api.AuthApi;
import com.aniruddho_roy.delete.delete.api.DatabaseApi;
import com.aniruddho_roy.delete.delete.api.ProjectApi;
import com.aniruddho_roy.delete.delete.ui.*;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import static com.aniruddho_roy.delete.delete.additional.Constants.*;

public class SavedQueries extends BaseScreen {
    private final DatabaseApi api = new DatabaseApi();
    private final String connectionId;
    private final Runnable reload;
    private final Card card = new Card();
    private final Label error = new Label();
    private final String projectId;

    public SavedQueries(Navigator navigator, String projectId, String projectName, String connectionId, String connectionName) {
        super(navigator);
        this.projectId = projectId;
        this.connectionId = connectionId;
        reload = () -> navigator.loadSavedQueriesScreen(projectId, projectName, connectionId, connectionName);
        ((Sidebar) getLeft()).setActive("Projects");
        Label title = new Label(connectionName + " · Saved queries and run history");
        title.setStyle("-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("text") + ";");
        ActionButton back = button("SQL workspace", "back",
                () -> navigator.loadSQLWorkspaceScreen(projectId, projectName, connectionId, connectionName));
        error.setId("saved-error");
        error.setStyle("-fx-text-fill: " + COLORS.get("error") + ";");
        error.setWrapText(true);
        error.managedProperty().bind(error.visibleProperty());
        VBox page = new VBox(14, back, title, new HBox(8, button("Saved queries", "all", this::list),
                button("Run history", "history", () -> history(null, 0))), error, card);
        page.setPadding(new Insets(28));
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: " + COLORS.get("background") + ";");
        setCenter(scroll);
        list();
    }

    private void list() {
        try {
            JsonNode queries = api.listSaved(connectionId);
            clear("list");
            card.getChildren().add(new Label("Saved queries"));
            for (JsonNode query : queries) {
                String id = query.path("id").asText();
                card.getChildren().add(new InfoRow("SQL", query.path("name").asText(), runs(query),
                        new ActionButton("Open", () -> details(id), false)));
            }
            if (queries.isEmpty()) card.getChildren().add(new Label("No saved queries yet."));
        } catch (Exception failure) {
            showError(failure.getMessage());
        }
    }

    private void details(String id) {
        try {
            JsonNode query = api.getSaved(id);
            String me = new AuthApi().getProfile().required("id").asText();
            boolean canEdit = me.equals(query.path("created_by").asText())
                    || me.equals(new ProjectApi().getProject(projectId).required("owner_id").asText());
            clear("details");
            card.getChildren().add(new Label(query.path("name").asText() + " · " + runs(query)));
            String description = query.path("description").asText("");
            if (!description.isBlank()) {
                Label note = new Label(description);
                note.setWrapText(true);
                card.getChildren().add(note);
            }
            TextArea sql = sqlField(query.path("sql_code").asText(), false);
            HBox actions = new HBox(8, button("Run saved query", "run", () -> execute(id)),
                    button("Query history", "query-history", () -> history(id, 0)));
            if (canEdit) actions.getChildren().addAll(button("Edit", "edit", () -> edit(query)),
                    button("Delete", "delete", () -> delete(id)));
            card.getChildren().addAll(sql, actions);
        } catch (Exception failure) {
            showError(failure.getMessage());
        }
    }

    private void edit(JsonNode query) {
        clear("form");
        String id = query.path("id").asText();
        TextField name = new TextField(query.path("name").asText());
        name.setId("saved-name");
        TextField description = new TextField(query.path("description").asText(""));
        description.setId("saved-description");
        TextArea sql = sqlField(query.path("sql_code").asText(), true);
        ActionButton save = button("Save changes", "update", () -> {
            if (name.getText().isBlank() || sql.getText().isBlank()) {
                showError("Enter a query name and SQL.");
                return;
            }
            try {
                api.updateSaved(id, name.getText().strip(), description.getText().strip(), sql.getText().strip());
                reload.run();
            } catch (Exception failure) {
                showError(failure.getMessage());
            }
        });
        card.getChildren().addAll(new Label("Query name"), name, new Label("Description (optional)"), description,
                new Label("SQL"), sql, new HBox(8, save, button("Cancel", "cancel", () -> details(id))));
    }

    private void delete(String id) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete this saved query and its run history?",
                ButtonType.OK, ButtonType.CANCEL);
        confirm.initOwner(getScene().getWindow());
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        try {
            api.deleteSaved(id);
            reload.run();
        } catch (Exception failure) {
            showError(failure.getMessage());
        }
    }

    private void execute(String id) {
        try {
            JsonNode run = api.executeSaved(id);
            result(run, () -> details(id));
        } catch (Exception failure) {
            showError(failure.getMessage());
        }
    }
    private static String truncate(String s, int max) {
        if (s == null || s.length() <= max) return s;
        if (max <= 3) return s.substring(0, max);
        return s.substring(0, max - 3) + "...";
    }
    private void history(String queryId, int offset) {
        try {
            JsonNode history = api.listRuns(connectionId, queryId, PAGE_SIZE + 1, offset);
            clear("runs");
            card.getChildren().add(new Label(queryId == null ? "All query runs" : "Runs for this saved query"));
            for (int i = 0; i < Math.min(history.size(), PAGE_SIZE); i++) {
                JsonNode run = history.get(i);
                card.getChildren().add(new InfoRow("SQL",truncate(run.path("sql_code").asText(),100) , runInfo(run),
                        new ActionButton("View result", () -> result(run, () -> history(queryId, offset)), false)));
            }
            if (history.isEmpty()) card.getChildren().add(new Label("No runs yet."));
            ActionButton newer = button("Newer", "newer", () -> history(queryId, offset - PAGE_SIZE));
            ActionButton older = button("Older", "older", () -> history(queryId, offset + PAGE_SIZE));
            newer.setDisable(offset == 0);
            older.setDisable(history.size() <= PAGE_SIZE);
            card.getChildren().add(new HBox(8, newer, older));
        } catch (Exception failure) {
            showError(failure.getMessage());
        }
    }

    private void result(JsonNode run, Runnable back) {
        clear("run-details");
        VBox output = new VBox(8);
        output.setId("saved-result");
        String state = run.path("status").asText();
        if ("succeeded".equals(state)) SQLWorkspace.showResult(output, run.path("result_json"));
        else {
            Label message = new Label(run.path("error_message").asText("Query " + state + "."));
            message.setWrapText(true);
            output.getChildren().add(message);
        }
        card.getChildren().addAll(new Label(runInfo(run)), sqlField(run.path("sql_code").asText(), false),
                output, button("Back", "result-back", back));
    }

    private static String runs(JsonNode query) {
        int count = query.path("run_count").asInt();
        return count + (count == 1 ? " run" : " runs");
    }

    private static String runInfo(JsonNode run) {
        return run.path("executed_by_name").asText() + " · " + run.path("executed_at").asText().replace('T', ' ')
                + " · " + run.path("status").asText();
    }

    private static TextArea sqlField(String text, boolean editable) {
        TextArea sql = new TextArea(text);
        sql.setWrapText(true);
        sql.setPrefRowCount(4);
        sql.setEditable(editable);
        sql.setId("saved-sql");
        return sql;
    }

    private static ActionButton button(String text, String id, Runnable action) {
        ActionButton button = new ActionButton(text, action, false);
        button.setId("saved-" + id);
        return button;
    }

    private void clear(String id) {
        card.getChildren().clear();
        card.setId("saved-" + id);
        error.setVisible(false);
    }

    private void showError(String message) {
        error.setText(message == null || message.isBlank() ? "Query request failed." : message);
        error.setVisible(true);
    }
}
