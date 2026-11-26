package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.api.AuthApi;
import com.aniruddho_roy.delete.delete.api.ProjectApi;
import com.aniruddho_roy.delete.delete.api.TaskApi;
import com.aniruddho_roy.delete.delete.ui.*;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;
import static com.aniruddho_roy.delete.delete.additional.Constants.PAGE_SIZE;

public class PrivateTasks extends BaseScreen {
    private static final String[] STATUSES = {"todo", "in_progress", "blocked", "done", "cancelled"};
    private final String projectId;
    private final String projectName;
    private final String idPrefix;
    private final Map<String, Choice> members = new LinkedHashMap<>();
    private final Map<String, Choice> repositories = new LinkedHashMap<>();
    private final ActionButton add = new ActionButton("New task", () -> showForm(null), true);
    private boolean canManage;
    private int offset;
    private final ComboBox<String> filter = new ComboBox<>();
    private final ActionButton previous = new ActionButton("Previous", () -> loadTasks(offset - PAGE_SIZE), false);
    private final ActionButton next = new ActionButton("Next", () -> loadTasks(offset + PAGE_SIZE), false);
    private final TaskApi api = new TaskApi();
    private final Label error = new Label();
    private final Card list = new Card();
    private final VBox rows = new VBox(12);
    private final VBox body = new VBox(list);

    public PrivateTasks(Navigator navigator) {
        this(navigator, null, null);
    }

    protected PrivateTasks(Navigator navigator, String projectId, String projectName) {
        super(navigator);
        this.projectId = projectId;
        this.projectName = projectName;
        idPrefix = projectId == null ? "private-task-" : "project-task-";
        if (projectId != null) ((Sidebar) getLeft()).setActive("Projects");
        Label heading = new Label(projectId == null ? "Private tasks" : projectName + " · Tasks");
        heading.setStyle("-fx-font-size: 28; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("text") + ";");
        ActionButton refresh = new ActionButton("Refresh", this::refresh, false);
        add.managedProperty().bind(add.visibleProperty());
        add.setId(idPrefix + "add");
        refresh.setId(idPrefix + "refresh");
        rows.setId(idPrefix + "list");
        filter.setId(idPrefix + "filter");
        previous.setId(idPrefix + "previous");
        next.setId(idPrefix + "next");
        filter.getItems().add("All statuses");
        filter.getItems().addAll(STATUSES);
        filter.setValue("All statuses");
        filter.setOnAction(event -> loadTasks(0));
        list.getChildren().addAll(new HBox(8, add, filter, refresh), rows, new HBox(8, previous, next));

        error.setId(idPrefix + "error");
        error.setStyle("-fx-text-fill: " + COLORS.get("error") + ";");
        error.setWrapText(true);
        error.managedProperty().bind(error.visibleProperty());
        error.setVisible(false);
        VBox page = new VBox(16, heading, error, body);
        if (projectId != null) {
            ActionButton back = new ActionButton("Back to project", () -> navigator.loadProjectDetailsScreen(projectId), false);
            back.setId(idPrefix + "back");
            page.getChildren().addFirst(back);
        }
        page.setPadding(new Insets(28));
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: " + COLORS.get("background") + ";");
        setCenter(scroll);
        refresh();
    }

    private void refresh() {
        canManage = projectId == null;
        add.setVisible(canManage);
        if (projectId != null) {
            try {
                ProjectApi projects = new ProjectApi();
                String owner = projects.getProject(projectId).required("owner_id").asText();
                boolean ownerSignedIn = owner.equals(new AuthApi().getProfile().required("id").asText());
                members.clear();
                repositories.clear();
                for (JsonNode person : projects.listMembers(projectId)) {
                    String id = person.required("user_id").asText();
                    String name = person.required("full_name").asText() + " (" + person.path("email").asText() + ")";
                    members.put(id, new Choice(id, name));
                }
                for (JsonNode repo : projects.listRepositories(projectId)) {
                    String id = repo.required("id").asText();
                    repositories.put(id, new Choice(id, repo.required("name").asText()));
                }
                canManage = ownerSignedIn;
                add.setVisible(canManage);
            } catch (Exception problem) {
                rows.getChildren().clear();
                showError(problem.getMessage());
                return;
            }
        }
        loadTasks(offset);
    }

    private void loadTasks(int start) {
        offset = start;
        rows.getChildren().clear();
        previous.setDisable(start == 0);
        next.setDisable(true);
        try {
            String status = filter.getValue().equals("All statuses") ? null : filter.getValue();
            JsonNode tasks = api.listTasks(projectId, status, PAGE_SIZE + 1, start);
            for (int i = 0; i < Math.min(tasks.size(), PAGE_SIZE); i++) {
                JsonNode task = tasks.get(i);
                if (projectId == null && task.hasNonNull("project_id")) continue;
                String summary = task.path("status").asText().replace('_', ' ') + " · "
                        + task.path("priority").asText() + " priority";
                String description = task.path("description").asText("");
                if (!description.isBlank()) summary += "\n" + description;
                if (projectId != null) {
                    Choice assignee = members.get(task.path("assignee_id").asText());
                    Choice repo = repositories.get(task.path("repo_id").asText());
                    summary += "\n" + (assignee == null ? "Unassigned" : assignee.name());
                    if (repo != null) summary += " · " + repo.name();
                }
                HBox actions = canManage ? new HBox(8, new ActionButton("Edit", () -> showForm(task), false),
                        new ActionButton("Delete", () -> deleteTask(task), false)) : null;
                rows.getChildren().add(new InfoRow("T", task.path("title").asText(), summary, actions));
            }
            next.setDisable(tasks.size() <= PAGE_SIZE);
            if (rows.getChildren().isEmpty()) rows.getChildren().add(new Label(projectId == null ? "No private tasks found." : "No project tasks found."));
            error.setVisible(false);
        } catch (Exception problem) {
            showError(problem.getMessage());
        }
    }

    private void showForm(JsonNode task) {
        FormField title = new FormField("Title");
        TextArea description = new TextArea();
        description.setPrefRowCount(3);
        description.setWrapText(true);
        ComboBox<String> status = new ComboBox<>();
        status.getItems().addAll(STATUSES);
        ComboBox<String> priority = new ComboBox<>();
        priority.getItems().addAll("low", "medium", "high", "urgent");
        title.setId(idPrefix + "title");
        description.setId(idPrefix + "description");
        status.setId(idPrefix + "status");
        priority.setId(idPrefix + "priority");
        status.setValue(task == null ? "todo" : task.path("status").asText());
        priority.setValue(task == null ? "medium" : task.path("priority").asText());
        if (task != null) {
            title.setText(task.path("title").asText());
            description.setText(task.path("description").asText(""));
        }
        Card form = new Card();
        form.getChildren().addAll(new Label(task == null ? "New task" : "Edit task"), title,
                new VBox(6, new Label("Description (optional)"), description),
                new HBox(16, new VBox(6, new Label("Status"), status), new VBox(6, new Label("Priority"), priority)));
        ComboBox<Choice> assignee = choiceBox("assignee", "Unassigned", members, task, "assignee_id");
        ComboBox<Choice> repo = choiceBox("repository", "No repository", repositories, task, "repo_id");
        if (projectId != null) form.getChildren().addAll(
                new VBox(6, new Label("Assign to"), assignee), new VBox(6, new Label("Repository"), repo));
        ActionButton save = new ActionButton("Save task", () -> saveTask(task, title.getText().trim(),
                description.getText(), status.getValue(), priority.getValue(), repo.getValue().id(), assignee.getValue().id()), true);
        ActionButton cancel = new ActionButton("Cancel", () -> {
            body.getChildren().setAll(list);
            error.setVisible(false);
        }, false);
        save.setId(idPrefix + "save");
        cancel.setId(idPrefix + "cancel");
        form.getChildren().add(new HBox(8, save, cancel));
        body.getChildren().setAll(form);
        error.setVisible(false);
    }

    private record Choice(String id, String name) {
        @Override public String toString() { return name; }
    }

    private ComboBox<Choice> choiceBox(String id, String empty, Map<String, Choice> choices, JsonNode task, String field) {
        ComboBox<Choice> box = new ComboBox<>();
        box.setId(idPrefix + id);
        Choice none = new Choice(null, empty);
        box.getItems().add(none);
        box.getItems().addAll(choices.values());
        box.setValue(task == null ? none : choices.getOrDefault(task.path(field).asText(), none));
        return box;
    }

    private void saveTask(JsonNode task, String title, String description, String status, String priority,
                          String repoId, String assigneeId) {
        if (title.isEmpty()) {
            showError("Enter a task title.");
            return;
        }
        try {
            if (task == null) {
                api.createTask(projectId, title, description, status, priority, repoId, assigneeId);
            } else {
                api.updateTask(task.path("id").asText(), title, description, status, priority, repoId, assigneeId);
            }
            reload();
        } catch (Exception problem) {
            showError(problem.getMessage());
        }
    }

    private void deleteTask(JsonNode task) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.initOwner(getScene().getWindow());
        confirm.setTitle("Delete task");
        confirm.setHeaderText("Delete " + task.path("title").asText() + "?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        try {
            api.deleteTask(task.path("id").asText());
            reload();
        } catch (Exception problem) {
            showError(problem.getMessage());
        }
    }

    private void reload() {
        if (projectId == null) navigator.loadPrivateTasksScreen();
        else navigator.loadProjectTasksScreen(projectId, projectName);
    }

    private void showError(String message) {
        error.setText(message == null || message.isBlank() ? "Task request failed." : message);
        error.setVisible(true);
    }
}
