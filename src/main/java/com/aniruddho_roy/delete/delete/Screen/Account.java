package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.Screen.Adminscreen.AdminScreen;
import com.aniruddho_roy.delete.delete.api.AuthApi;
import com.aniruddho_roy.delete.delete.api.UserApi;
import com.aniruddho_roy.delete.delete.storage.TokenStorage;
import com.aniruddho_roy.delete.delete.ui.ActionButton;
import com.aniruddho_roy.delete.delete.ui.BaseScreen;
import com.aniruddho_roy.delete.delete.ui.Card;
import com.aniruddho_roy.delete.delete.ui.FormField;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;

public class Account extends BaseScreen {
    private final AuthApi auth = new AuthApi();
    private final FormField name = new FormField("Full name");
    private final FormField email = new FormField("Email");
    private final FormField currentPassword = new FormField("Current password", true);
    private final FormField newPassword = new FormField("New password", true);
    private final HBox forms = new HBox(16);
    private final GridPane summary = new GridPane();
    private final Label status = new Label();

    private final ActionButton admin = new ActionButton("Administration", this::openAdmin, false);

    public Account(Navigator navigator) {
        super(navigator);
        Label title = heading("Account", 28);
        title.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(title, Priority.ALWAYS);
        ActionButton signOut = new ActionButton("Sign out", () -> {
            TokenStorage.removeToken();
            navigator.loadAuthScreen();
        }, false);
        signOut.setId("account-sign-out");
        ActionButton refresh = new ActionButton("Refresh", this::load, false);
        refresh.setId("account-refresh");
        admin.managedProperty().bind(admin.visibleProperty());
        admin.setVisible(false);
        HBox header = new HBox(12, title, admin, refresh, signOut);
        header.setAlignment(Pos.CENTER_LEFT);

        name.setId("account-name");
        email.setId("account-email");
        currentPassword.setId("account-current-password");
        newPassword.setId("account-new-password");
        ActionButton save = new ActionButton("Save profile", this::saveProfile, true);
        save.setId("account-save");
        ActionButton change = new ActionButton("Change password", this::changePassword, false);
        change.setId("account-change-password");
        Card personal = new Card();
        personal.getChildren().addAll(heading("Profile", 17), name, email, save);
        Card password = new Card();
        password.getChildren().addAll(heading("Password", 17), currentPassword, newPassword, change);
        HBox.setHgrow(personal, Priority.ALWAYS);
        HBox.setHgrow(password, Priority.ALWAYS);
        forms.getChildren().addAll(personal, password);

        Card activity = new Card();
        summary.setId("account-summary");
        summary.setVgap(16);
        summary.setHgap(12);
        for (int i = 0; i < 4; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(25);
            summary.getColumnConstraints().add(column);
        }
        activity.getChildren().addAll(heading("Workspace activity", 17), summary);
        status.setId("account-status");
        status.setStyle("-fx-text-fill: " + COLORS.get("error") + ";");
        status.setWrapText(true);
        status.managedProperty().bind(status.visibleProperty());
        VBox page = new VBox(18, header, status, activity, forms);
        page.setPadding(new Insets(28));
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: " + COLORS.get("background") + ";");
        setCenter(scroll);
        forms.setDisable(true);
        load();
    }

    private void load() {
        admin.setVisible(false);
        try {
            JsonNode profile = auth.getProfile();
            admin.setVisible(profile.path("is_admin").asBoolean());
            JsonNode totals = new UserApi().mySummary();
            name.setText(profile.path("full_name").asText());
            email.setText(profile.path("email").asText());
            summary.getChildren().clear();
            metric(totals, "total_projects", "Projects");
            metric(totals, "credits", "AI credits");
            metric(totals, "owned_models", "My AI models");
            metric(totals, "saved_queries", "Saved queries");
            metric(totals, "query_runs", "Query runs");
            metric(totals, "successful_queries", "Successful queries");
            metric(totals, "pr_analyses", "PR analyses");
            forms.setDisable(false);
            status.setVisible(false);
        } catch (Exception error) {
            showError(error.getMessage());
        }
    }


    private void openAdmin() {
        try {
            JsonNode me = auth.getAdminProfile();
            if (!me.path("is_admin").asBoolean()) throw new Exception("Administrator access required.");
            ScrollPane page = new ScrollPane(new AdminScreen(navigator, me.required("id").asText()));
            page.setFitToWidth(true);
            setCenter(page);
        } catch (Exception ex) {
            admin.setVisible(false);
            showError(ex.getMessage());
        }
    }

    private void metric(JsonNode data, String key, String caption) {
        int index = summary.getChildren().size();
        Label label = new Label(caption);
        label.setStyle("-fx-text-fill: " + COLORS.get("muted") + ";");
        summary.add(new VBox(3, heading(data.path(key).asText("—"), 21), label), index % 4, index / 4);
    }

    private void saveProfile() {
        String fullName = name.getText().trim();
        String address = email.getText().trim();
        if (fullName.isEmpty() || address.isEmpty()) {
            showError("Enter your full name and email.");
            return;
        }
        try {
            auth.updateProfile(fullName, address);
            navigator.loadAccountScreen();
        } catch (Exception error) {
            showError(error.getMessage());
        }
    }

    private void changePassword() {
        String current = currentPassword.getText();
        String replacement = newPassword.getText();
        if (current.isEmpty() || replacement.length() < 8) {
            showError("Enter your current password and a new password of at least 8 characters.");
            return;
        }
        try {
            auth.changePassword(current, replacement);
            navigator.loadAccountScreen();
        } catch (Exception error) {
            showError(error.getMessage());
        }
    }

    private void showError(String reason) {
        status.setText(reason == null || reason.isBlank() ? "Request failed." : reason);
        status.setVisible(true);
    }

    private Label heading(String text, int size) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: " + size + "px; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("text") + ";");
        return label;
    }
}
