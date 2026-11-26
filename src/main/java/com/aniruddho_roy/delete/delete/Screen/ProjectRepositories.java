package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.api.AuthApi;
import com.aniruddho_roy.delete.delete.api.ProjectApi;
import com.aniruddho_roy.delete.delete.ui.*;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.StringJoiner;

import static com.aniruddho_roy.delete.delete.additional.Constants.*;

public class ProjectRepositories extends BaseScreen {
    private final ProjectApi api = new ProjectApi();
    private final String projectId;
    private final String projectName;
    private final Card content = new Card();
    private final Label error = new Label();

    public ProjectRepositories(Navigator navigator, String projectId, String projectName) {
        super(navigator);
        this.projectId = projectId;
        this.projectName = projectName;
        ((Sidebar) getLeft()).setActive("Projects");
        Label heading = new Label(projectName + " · Repositories");
        heading.setStyle("-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("text") + ";");
        ActionButton back = new ActionButton("Back to project", () -> navigator.loadProjectDetailsScreen(projectId), false);
        back.setId("repos-back");
        error.setId("repos-error");
        error.setWrapText(true);
        error.setStyle("-fx-text-fill: " + COLORS.get("error") + ";");
        error.managedProperty().bind(error.visibleProperty());
        error.setVisible(false);
        VBox page = new VBox(16, back, heading, error, content);
        page.setPadding(new Insets(28));
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: " + COLORS.get("background") + ";");
        setCenter(scroll);
        load();
    }

    private void load() {
        HBox actions = new HBox(8, new ActionButton("Refresh", this::load, false));
        VBox rows = new VBox(12);
        rows.setId("repos-list");
        content.getChildren().setAll(actions, rows);
        error.setVisible(false);
        try {
            String ownerId = api.getProject(projectId).required("owner_id").asText();
            boolean manager = ownerId.equals(new AuthApi().getProfile().required("id").asText());
            if (manager) {
                ActionButton add = new ActionButton("Add repository", () -> form(null), true);
                add.setId("repos-add");
                actions.getChildren().add(add);
            }
            for (JsonNode repo : api.listRepositories(projectId)) {
                HBox buttons = new HBox(6, new ActionButton("Open PRs", () -> pulls(repo, 1), false));
                if (manager) buttons.getChildren().addAll(new ActionButton("Edit", () -> form(repo), false),
                        new ActionButton("Delete", () -> remove(repo), false));
                rows.getChildren().add(new InfoRow("R", repo.path("name").asText(),
                        repo.path("repo_url").asText() + "\nBranch: " + repo.path("default_branch").asText(), buttons));
            }
            if (rows.getChildren().isEmpty()) rows.getChildren().add(new Label("No repositories added."));
        } catch (Exception failure) {
            showError(failure.getMessage());
        }
    }

    private void form(JsonNode repo) {
        FormField name = new FormField("Repository name");
        FormField url = new FormField("GitHub URL");
        FormField branch = new FormField("Default branch");
        name.setId("repo-name");
        url.setId("repo-url");
        branch.setId("repo-branch");
        branch.setText(repo == null ? "main" : repo.path("default_branch").asText());
        if (repo != null) {
            name.setText(repo.path("name").asText());
            url.setText(repo.path("repo_url").asText());
        }
        ActionButton save = new ActionButton("Save repository", () -> {
            try {
                String label = name.getText().trim(), link = url.getText().trim(), defaultBranch = branch.getText().trim();
                if (repo == null) api.addRepository(projectId, label, link, defaultBranch);
                else api.updateRepository(projectId, repo.required("id").asText(), label, link, defaultBranch);
                navigator.loadProjectRepositoriesScreen(projectId, projectName);
            } catch (Exception failure) {
                showError(failure.getMessage());
            }
        }, true);
        save.setId("repo-save");
        ActionButton cancel = new ActionButton("Cancel", this::load, false);
        cancel.setId("repo-cancel");
        content.getChildren().setAll(new Label(repo == null ? "Add repository" : "Edit repository"), name, url, branch,
                new HBox(8, save, cancel));
        error.setVisible(false);
    }

    private void remove(JsonNode repo) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.initOwner(getScene().getWindow());
        confirm.setHeaderText("Remove " + repo.path("name").asText() + " from this project?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        try {
            api.deleteRepository(projectId, repo.required("id").asText());
            navigator.loadProjectRepositoriesScreen(projectId, projectName);
        } catch (Exception failure) {
            showError(failure.getMessage());
        }
    }

    private void pulls(JsonNode repo, int page) {
        try {
            String repoId = repo.required("id").asText();
            JsonNode requests = api.listPullRequests(projectId, repoId, page, PAGE_SIZE);
            VBox rows = new VBox(12);
            rows.setId("repo-pulls");
            for (JsonNode pull : requests) {
                int number = pull.required("number").asInt();
                String link = pull.path("url").asText();
                StringJoiner tags = new StringJoiner(" · ");
                tags.add(pull.path("status").asText());
                pull.path("labels").forEach(label -> tags.add(label.asText()));
                ActionButton copy = new ActionButton("Copy link", () -> {
                    ClipboardContent copied = new ClipboardContent();
                    copied.putString(link);
                    Clipboard.getSystemClipboard().setContent(copied);
                }, false);
                ActionButton analyze = new ActionButton("Analyze", () -> navigator.loadPullRequestAnalysisScreen(
                        projectId, repoId, repo.path("name").asText(), number, pull.path("name").asText()), false);
                rows.getChildren().add(new InfoRow("PR", "#" + number + " " + pull.path("name").asText(),
                        tags + "\n" + link, new HBox(6, copy, analyze)));
            }
            ActionButton newer = new ActionButton("Newer", () -> pulls(repo, page - 1), false);
            ActionButton older = new ActionButton("Older", () -> pulls(repo, page + 1), false);
            newer.setId("pulls-newer");
            older.setId("pulls-older");
            newer.setDisable(page == 1);
            older.setDisable(requests.size() < PAGE_SIZE);
            if (requests.isEmpty()) rows.getChildren().add(new Label("No open pull requests on this page."));
            content.getChildren().setAll(new Label(repo.path("name").asText() + " · Open pull requests"),
                    new HBox(8, new ActionButton("Repositories", this::load, false),
                            new ActionButton("Refresh", () -> pulls(repo, 1), false), newer, older), rows);
            error.setVisible(false);
        } catch (Exception failure) {
            showError(failure.getMessage());
        }
    }

    private void showError(String reason) {
        error.setText(reason == null || reason.isBlank() ? "Repository request failed." : reason);
        error.setVisible(true);
    }
}
