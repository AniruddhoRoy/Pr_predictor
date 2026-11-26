package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.api.*;
import com.aniruddho_roy.delete.delete.ui.*;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;

import static com.aniruddho_roy.delete.delete.additional.Constants.*;

public class Dashboard extends BaseScreen {
    private final HBox stats = new HBox(12);
    private final VBox projectList = new VBox(12);
    private final Label message = new Label();
    private final ActionButton refresh = new ActionButton("Refresh", this::loadDashboard, false);

    public Dashboard(Navigator navigator) {
        super(navigator);
        setCenter(buildPage());
        loadDashboard();
    }

    private ScrollPane buildPage() {
        Label title = heading("Dashboard", 28);
        HBox.setHgrow(title, Priority.ALWAYS);
        title.setMaxWidth(Double.MAX_VALUE);
        HBox header = new HBox(12, title, refresh);
        header.setAlignment(Pos.CENTER_LEFT);

        Label projectTitle = heading("Recent projects", 17);
        projectTitle.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(projectTitle, Priority.ALWAYS);
        HBox projectHeader = new HBox(12, projectTitle, new ActionButton("View all", navigator::loadProjectsScreen, false));
        projectHeader.setAlignment(Pos.CENTER_LEFT);
        Card projects = new Card();
        projects.getChildren().addAll(projectHeader, projectList);
        HBox.setHgrow(projects, Priority.ALWAYS);

        Card actions = new Card();
        actions.setPrefWidth(260);
        actions.getChildren().addAll(heading("Quick actions", 17),
                new ActionButton("Open private tasks", navigator::loadPrivateTasksScreen, false),
                new ActionButton("Browse AI models", navigator::loadAIModelsScreen, false),
                new ActionButton("Open messages", navigator::loadMessagesScreen, false));

        Card credits = new Card();
        credits.getChildren().addAll(heading("AI credits", 17),
                new Label("System models use " + SHARED_MODEL_CREDIT_COST + " credits per request. Your own models are free to use."),
                new ActionButton("My AI models", navigator::loadAIModelsScreen, true));

        message.setWrapText(true);
        message.managedProperty().bind(message.visibleProperty());
        VBox page = new VBox(20, header, message, stats, new HBox(16, projects, actions), credits);
        page.setPadding(new Insets(28));
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background: " + COLORS.get("background") + "; -fx-background-color: " + COLORS.get("background") + ";");
        return scroll;
    }

    private void loadDashboard() {
        refresh.setDisable(true);
        showMessage("Loading dashboard…", "muted");
        Thread.startVirtualThread(() -> {
            try {
                JsonNode summary = new UserApi().mySummary();
                String projectCount = summary.required("total_projects").asText();
                String credits = summary.required("credits").asText();
                JsonNode projects = new ProjectApi().listProjects();
                int tasks = countPrivateTasks();
                int models = new LlmApi().listModels().size();
                Platform.runLater(() -> {
                    stats.getChildren().setAll(
                            stat("Projects", projectCount, "Projects you belong to"),
                            stat("Private tasks", String.valueOf(tasks), "Tasks in your personal list"),
                            stat("AI credits", credits, "Available to spend"),
                            stat("AI models", String.valueOf(models), "Personal and shared models"));
                    showProjects(projects);
                    showMessage("", "muted");
                    refresh.setDisable(false);
                });
            } catch (Exception error) {
                Platform.runLater(() -> {
                    String reason = error.getMessage();
                    showMessage(reason == null || reason.isBlank() ? "Could not load the dashboard." : reason, "error");
                    refresh.setDisable(false);
                });
            }
        });
    }

    private int countPrivateTasks() throws Exception {
        TaskApi api = new TaskApi();
        int total = 0;
        int pageSize = 100;
        int count;
        do {
            count = api.listTasks(null, null, pageSize, total).size();
            total += count;
        } while (count == pageSize);
        return total;
    }

    private void showProjects(JsonNode projects) {
        projectList.getChildren().clear();
        if (projects.isEmpty()) projectList.getChildren().add(new Label("No projects yet."));
        for (int i = 0; i < Math.min(3, projects.size()); i++) {
            JsonNode project = projects.get(i);
            String name = project.path("name").asText();
            String initial = name.isEmpty() ? "" : name.substring(0, name.offsetByCodePoints(0, 1));
            String status = project.path("status").asText().replace('_', ' ');
            projectList.getChildren().add(new InfoRow(initial, name, project.path("description").asText(""),
                    new Badge(status, "primary")));
        }
    }

    private void showMessage(String text, String color) {
        message.setText(text);
        message.setVisible(!text.isEmpty());
        message.setStyle("-fx-text-fill: " + COLORS.get(color) + ";");
    }

    private Label heading(String text, int size) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: " + size + "px; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("text") + ";");
        return label;
    }

    private StatCard stat(String title, String value, String note) {
        StatCard card = new StatCard(title, value, note);
        card.setPrefWidth(200);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }
}
