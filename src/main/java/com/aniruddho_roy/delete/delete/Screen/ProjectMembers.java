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

import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;

public class ProjectMembers extends BaseScreen {
    private final ProjectApi api = new ProjectApi();
    private final String projectId;
    private final String projectName;
    private final VBox content = new VBox(16);
    private final Label error = new Label();

    public ProjectMembers(Navigator navigator, String projectId, String projectName) {
        super(navigator);
        this.projectId = projectId;
        this.projectName = projectName;
        ((Sidebar) getLeft()).setActive("Projects");
        Label title = new Label(projectName + " · Members");
        title.setStyle("-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("text") + ";");
        title.setWrapText(true);
        ActionButton back = new ActionButton("Back to project", () -> navigator.loadProjectDetailsScreen(projectId), false);
        ActionButton refresh = new ActionButton("Refresh", this::load, false);
        back.setId("project-members-back");
        refresh.setId("project-members-refresh");
        error.setId("project-members-error");
        error.setStyle("-fx-text-fill: " + COLORS.get("error") + ";");
        error.setWrapText(true);
        error.managedProperty().bind(error.visibleProperty());
        VBox page = new VBox(16, new HBox(8, back, refresh), title, error, content);
        page.setPadding(new Insets(28));
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: " + COLORS.get("background") + ";");
        setCenter(scroll);
        load();
    }

    private void load() {
        content.getChildren().clear();
        error.setVisible(false);
        try {
            String ownerId = api.getProject(projectId).required("owner_id").asText();
            boolean manager = ownerId.equals(new AuthApi().getProfile().required("id").asText());
            Card roster = new Card();
            roster.setId("project-members-list");
            for (JsonNode member : api.listMembers(projectId)) {
                String userId = member.path("user_id").asText();
                boolean owner = ownerId.equals(userId);
                HBox actions = new HBox(8, new Label(owner ? "Manager" : "Member"));
                if (manager && !owner) actions.getChildren().add(new ActionButton("Remove", () -> remove(member), false));
                roster.getChildren().add(new InfoRow("P", member.path("full_name").asText(), member.path("email").asText(), actions));
            }
            content.getChildren().add(roster);
            if (manager) {
                content.getChildren().add(searchForm());
                showInvites();
            }
        } catch (Exception failure) {
            showError(failure);
        }
    }

    private Card searchForm() {
        TextField query = new TextField();
        query.setId("project-members-query");
        query.setPromptText("Name or email");
        VBox results = new VBox(8);
        results.setId("project-members-results");
        ActionButton search = new ActionButton("Search", () -> {
            results.getChildren().clear();
            if (query.getText().isBlank()) {
                error.setText("Enter a name or email.");
                error.setVisible(true);
                return;
            }
            try {
                for (JsonNode user : api.searchUsers(projectId, query.getText().trim())) {
                    ActionButton add = new ActionButton("Add", () -> addMember(user.path("id").asText()), false);
                    results.getChildren().add(new InfoRow("P", user.path("full_name").asText(), user.path("email").asText(), add));
                }
                if (results.getChildren().isEmpty()) results.getChildren().add(new Label("No matching users."));
                error.setVisible(false);
            } catch (Exception failure) {
                showError(failure);
            }
        }, true);
        search.setId("project-members-search");
        query.setOnAction(event -> search.fire());
        Card form = new Card();
        form.getChildren().addAll(new Label("Add a member"), new HBox(8, query, search), results);
        return form;
    }

    private void addMember(String userId) {
        try {
            api.addMember(projectId, userId);
            reload();
        } catch (Exception failure) {
            showError(failure);
        }
    }

    private void remove(JsonNode member) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Remove " + member.path("full_name").asText() + " from this project?");
        confirm.initOwner(getScene().getWindow());
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        try {
            api.removeMember(projectId, member.path("user_id").asText());
            reload();
        } catch (Exception failure) {
            showError(failure);
        }
    }

    private void showInvites() throws Exception {
        TextField code = new TextField();
        code.setId("project-members-code");
        code.setPromptText("New join code");
        ActionButton create = new ActionButton("Create code", () -> {
            try {
                api.createJoinCode(projectId, code.getText().trim(), "active");
                reload();
            } catch (Exception failure) {
                showError(failure);
            }
        }, true);
        create.setId("project-members-create-code");
        VBox codes = new VBox(8);
        codes.setId("project-members-codes");
        Card invites = new Card();
        invites.getChildren().addAll(new Label("Join codes"), new HBox(8, code, create), codes);
        content.getChildren().add(invites);
        for (JsonNode invite : api.listJoinCodes(projectId)) {
            String text = invite.path("code").asText();
            boolean active = invite.path("status").asText().equals("active");
            ActionButton copy = new ActionButton("Copy", () -> {
                ClipboardContent clipboard = new ClipboardContent();
                clipboard.putString(text);
                Clipboard.getSystemClipboard().setContent(clipboard);
            }, false);
            ActionButton toggle = new ActionButton(active ? "Disable" : "Enable", () -> {
                try {
                    api.updateJoinCode(projectId, invite.path("id").asText(), text, active ? "inactive" : "active");
                    reload();
                } catch (Exception failure) {
                    showError(failure);
                }
            }, false);
            codes.getChildren().add(new HBox(8, new Label(text), new Label(active ? "Active" : "Inactive"), copy, toggle));
        }
    }

    private void reload() {
        navigator.loadProjectMembersScreen(projectId, projectName);
    }

    private void showError(Exception failure) {
        String message = failure.getMessage();
        error.setText(message == null || message.isBlank() ? "Member request failed." : message);
        error.setVisible(true);
    }
}
