package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.api.DatabaseApi;
import com.aniruddho_roy.delete.delete.api.ProjectApi;
import com.aniruddho_roy.delete.delete.ui.*;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;

public class ProjectDetails extends BaseScreen {
    private final ProjectApi projects = new ProjectApi();
    private final String projectId;
    private final Label title = new Label("Project");
    private final Label error = new Label();
    private final VBox repositories = new VBox(10);
    private final VBox databases = new VBox(10);
    private final HBox navigation = new HBox(8);

    public ProjectDetails(Navigator navigator, String projectId) {
        super(navigator);
        this.projectId = projectId;
        ((Sidebar) getLeft()).setActive("Projects");
        title.setId("project-details-name");
        title.setWrapText(true);
        title.setStyle("-fx-font-size: 28; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("text") + ";");

        ActionButton back = button("Back to Projects", "project-details-back", navigator::loadProjectsScreen);
        ActionButton refresh = button("Refresh", "project-details-refresh", this::load);
        navigation.getChildren().addAll(
                button("Tasks", "project-details-tasks", () -> navigator.loadProjectTasksScreen(projectId, title.getText())),
                button("Members", "project-details-members", () -> navigator.loadProjectMembersScreen(projectId, title.getText())),
                button("Repositories", "project-details-repositories", () -> navigator.loadProjectRepositoriesScreen(projectId, title.getText())),
                button("Messages", "project-details-messages", () -> navigator.loadProjectMessagesScreen(projectId, title.getText())),
                button("Database connections", "project-details-connections", () -> navigator.loadDatabaseConnectionsScreen(projectId, title.getText())));
        error.setId("project-details-error");
        error.setWrapText(true);
        error.setStyle("-fx-text-fill: " + COLORS.get("error") + ";");
        error.managedProperty().bind(error.visibleProperty());
        repositories.setId("project-repo-summary");
        databases.setId("project-db-summary");

        VBox page = new VBox(16, new HBox(8, back, refresh), title, navigation, error,
                section("Repositories", repositories), section("Database connections", databases));
        page.setPadding(new Insets(28));
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: " + COLORS.get("background") + ";");
        setCenter(scroll);
        load();
    }

    private ActionButton button(String label, String id, Runnable action) {
        ActionButton button = new ActionButton(label, action, false);
        button.setId(id);
        return button;
    }

    private Card section(String name, VBox rows) {
        Label heading = new Label(name);
        heading.setStyle("-fx-font-size: 17; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("text") + ";");
        Card card = new Card();
        card.getChildren().addAll(heading, rows);
        return card;
    }

    private void load() {
        repositories.getChildren().clear();
        databases.getChildren().clear();
        try {
            title.setText(projects.getProject(projectId).required("name").asText());
            navigation.setDisable(false);
            error.setVisible(false);
        } catch (Exception failure) {
            navigation.setDisable(true);
            error.setText(reason(failure));
            error.setVisible(true);
            return;
        }
        try {
            JsonNode items = projects.listRepositories(projectId);
            for (JsonNode repo : items) {
                repositories.getChildren().add(new InfoRow("R", repo.path("name").asText(),
                        repo.path("repo_url").asText() + "  ·  " + repo.path("default_branch").asText(), null));
            }
            if (items.isEmpty()) repositories.getChildren().add(new Label("No repositories added."));
        } catch (Exception failure) {
            repositories.getChildren().add(new Label(reason(failure)));
        }
        try {
            JsonNode items = new DatabaseApi().listConnections(projectId);
            for (JsonNode db : items) {
                databases.getChildren().add(new InfoRow("DB", db.path("name").asText(),
                        db.path("database_name").asText() + "  ·  " + db.path("host").asText() + ":" + db.path("port").asText(), null));
            }
            if (items.isEmpty()) databases.getChildren().add(new Label("No database connections added."));
        } catch (Exception failure) {
            databases.getChildren().add(new Label(reason(failure)));
        }
    }

    private String reason(Exception failure) {
        return failure.getMessage() == null ? "Could not load project data." : failure.getMessage();
    }
}
