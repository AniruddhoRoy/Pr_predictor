package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.api.AuthApi;
import com.aniruddho_roy.delete.delete.api.ProjectApi;
import com.aniruddho_roy.delete.delete.ui.*;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;

public class Projects extends BaseScreen {
    private final ProjectApi api = new ProjectApi();
    private final Label error = new Label();
    private final TextField code = new TextField();
    private final VBox rows = new VBox(12);
    private final Card directory = new Card();
    private final VBox content = new VBox(directory);

    public Projects(Navigator navigator) {
        super(navigator);
        Label title = new Label("Projects");
        title.setStyle("-fx-font-size: 28; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("text") + ";");
        ActionButton create = new ActionButton("New project", () -> showForm(null), true);
        ActionButton refresh = new ActionButton("Refresh", this::load, false);
        ActionButton join = new ActionButton("Join project", this::join, false);
        create.setId("projects-new");
        refresh.setId("projects-refresh");
        join.setId("projects-join");
        code.setId("projects-code");
        code.setPromptText("Join code");
        code.setPrefHeight(36);
        code.setOnAction(event -> join());
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        rows.setId("projects-list");
        directory.getChildren().addAll(new HBox(8, create, refresh, space, code, join), rows);

        error.setId("projects-error");
        error.setWrapText(true);
        error.setStyle("-fx-text-fill: " + COLORS.get("error") + ";");
        error.managedProperty().bind(error.visibleProperty());
        error.setVisible(false);
        VBox page = new VBox(16, title, error, content);
        page.setPadding(new Insets(28));
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: " + COLORS.get("background") + ";");
        setCenter(scroll);
        load();
    }

    private void load() {
        try {
            String myId = new AuthApi().getProfile().path("id").asText();
            JsonNode projects = api.listProjects();
            rows.getChildren().clear();
            for (JsonNode project : projects) {
                boolean owner = myId.equals(project.path("owner_id").asText());
                String id = project.path("id").asText();
                HBox actions = new HBox(8, new ActionButton("Open", () -> navigator.loadProjectDetailsScreen(id), false));
                if (owner) {
                    actions.getChildren().addAll(new ActionButton("Edit", () -> showForm(project), false),
                            new ActionButton("Delete", () -> deleteProject(project), false));
                }
                String status = project.path("status").asText().replace('_', ' ');
                rows.getChildren().add(new InfoRow("P", project.path("name").asText(),
                        (owner ? "Manager" : "Member") + " · " + status, actions));
            }
            if (projects.isEmpty()) rows.getChildren().add(new Label("No projects yet."));
            error.setVisible(false);
        } catch (Exception problem) {
            showError(problem.getMessage());
        }
    }

    private void join() {
        String invite = code.getText().trim();
        if (invite.isEmpty()) {
            showError("Enter a join code.");
            return;
        }
        try {
            api.joinProject(invite);
            navigator.loadProjectsScreen();
        } catch (Exception problem) {
            showError(problem.getMessage());
        }
    }

    private void showForm(JsonNode project) {
        FormField name = new FormField("Project name");
        TextArea description = new TextArea();
        description.setPrefRowCount(3);
        description.setWrapText(true);
        // have to change this combo box
        ComboBox<String> status = new ComboBox<>();
        status.getItems().addAll("planned", "active", "on_hold", "completed", "archived");
        status.setValue("planned");
        FormField start = new FormField("Start date (YYYY-MM-DD, optional)");
        FormField deadline = new FormField("Deadline (YYYY-MM-DD, optional)");
        name.setId("project-name");
        description.setId("project-description");
        status.setId("project-status");
        start.setId("project-start");
        deadline.setId("project-deadline");
        if (project != null) {
            name.setText(project.path("name").asText());
            description.setText(project.path("description").asText(""));
            status.setValue(project.path("status").asText());
            start.setText(project.path("start_date").asText(""));
            deadline.setText(project.path("deadline").asText(""));
        }
        ActionButton save = new ActionButton("Save project", () -> save(project, name.getText().trim(),
                description.getText(), status.getValue(), start.getText().trim(), deadline.getText().trim()), true);
        ActionButton cancel = new ActionButton("Cancel", () -> {
            content.getChildren().setAll(directory);
            error.setVisible(false);
        }, false);
        save.setId("project-save");
        cancel.setId("project-cancel");
        Card form = new Card();
        form.getChildren().addAll(new Label(project == null ? "New project" : "Edit project"), name,
                new VBox(6, new Label("Description (optional)"), description), new VBox(6, new Label("Status"), status),
                new HBox(12, start, deadline), new HBox(8, save, cancel));
        content.getChildren().setAll(form);
        error.setVisible(false);
    }

    private void save(JsonNode project, String name, String description, String status, String start, String deadline) {
        if (name.isEmpty()) {
            showError("Enter a project name.");
            return;
        }
        if (start.isEmpty()) start = null;
        if (deadline.isEmpty()) deadline = null;
        try {
            if (project == null) {
                api.createProject(name, description, status, start, deadline);
            } else {
                api.updateProject(project.path("id").asText(), name, description, status, start, deadline);
            }
            navigator.loadProjectsScreen();
        } catch (Exception problem) {
            showError(problem.getMessage());
        }
    }

    private void deleteProject(JsonNode project) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "This also deletes the project's tasks, messages, and other records.");
        confirm.initOwner(getScene().getWindow());
        confirm.setHeaderText("Delete " + project.path("name").asText() + "?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        try {
            api.deleteProject(project.path("id").asText());
            navigator.loadProjectsScreen();
        } catch (Exception problem) {
            showError(problem.getMessage());
        }
    }

    private void showError(String reason) {
        error.setText(reason == null || reason.isBlank() ? "Project request failed." : reason);
        error.setVisible(true);
    }
}
