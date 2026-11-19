package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.SVGPath;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.additional.Constants.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class AuthPage extends StackPane {
    private final Main app;
    private final StackPane formPanel = new StackPane();
    private final VBox form = new VBox();
    private final TextField name = new TextField(), email = new TextField();
    private final PasswordField password = new PasswordField(), confirmPassword = new PasswordField();
    private final Label feedback = label("", "auth-feedback");
    private Button submit;
    private boolean creating;

    public AuthPage(Main app) {
        this.app = app;
        getStyleClass().add("auth-page");
        setPadding(new Insets(32));
        formPanel.getStyleClass().add("auth-form-panel");
        formPanel.setPadding(new Insets(36, 40, 36, 40));
        HBox.setHgrow(formPanel, Priority.ALWAYS);
        var shell = new HBox(story(), formPanel);
        shell.getStyleClass().add("auth-shell");
        shell.setMaxSize(AUTH_CARD_WIDTH, AUTH_CARD_HEIGHT);
        shell.setPrefSize(AUTH_CARD_WIDTH, AUTH_CARD_HEIGHT);
        shell.setMinHeight(AUTH_CARD_HEIGHT);
        getChildren().add(shell);
        form.setMaxWidth(LOGIN_FORM_WIDTH);
        form.setMaxHeight(Region.USE_PREF_SIZE);
        form.setId("auth-form");
        name.setId("auth-name"); name.setPromptText("Your full name");
        email.setId("auth-email"); email.setPromptText("you@example.com");
        password.setId("auth-password"); password.setPromptText("Enter your password");
        confirmPassword.setId("auth-confirm"); confirmPassword.setPromptText("Enter your password again");
        for (var field : new TextField[]{name, email, password, confirmPassword}) {
            field.getStyleClass().add("auth-input");
            field.setMaxWidth(Double.MAX_VALUE);
        }
        feedback.setId("auth-feedback"); feedback.setMinHeight(36);
        feedback.setMaxWidth(Double.MAX_VALUE);
        formPanel.getChildren().add(form);
        showForm(false, "");
    }

    private VBox story() {
        var logo = label("PR", "auth-logo");
        logo.setMinSize(44, 44); logo.setMaxSize(44, 44);
        var brand = new HBox(12, logo, label(APPLICATION_NAME, "auth-brand"));
        brand.setAlignment(Pos.CENTER_LEFT);
        var heading = label("Build better.\nWork together.", "auth-story-title");
        var description = label("Bring your projects, conversations, and AI tools into one focused workspace.", "auth-story-copy");
        var intro = new VBox(14, heading, description);
        var features = new VBox(18,
                feature("M3 7V5a2 2 0 0 1 2-2h5l2 3h7a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7Z",
                        "Keep projects moving", "Tasks and people, in one shared space."),
                feature("M8 5 2 12l6 7M16 5l6 7-6 7M14 3l-4 18",
                        "A little help from AI", "Review pull requests and generate SQL."),
                feature("M21 11a8 8 0 0 1-8 8H8l-5 3V7a4 4 0 0 1 4-4h6a8 8 0 0 1 8 8ZM7 9h9M7 13h6",
                        "Stay in the conversation", "Connect with your team and your projects."));
        var spacer = new Region(); VBox.setVgrow(spacer, Priority.ALWAYS);
        var panel = new VBox(brand, gap(40), intro, gap(32), features, spacer,
                label("YOUR NEXT PROJECT STARTS HERE", "auth-story-footer"));
        panel.setPadding(new Insets(36));
        panel.setMinWidth(AUTH_STORY_WIDTH); panel.setMaxWidth(AUTH_STORY_WIDTH);
        panel.getStyleClass().add("auth-story");
        return panel;
    }

    private HBox feature(String path, String title, String description) {
        var icon = new SVGPath(); icon.setContent(path); icon.getStyleClass().add("auth-feature-icon");
        var tile = new StackPane(icon); tile.getStyleClass().add("auth-feature-tile");
        tile.setMinSize(44, 44); tile.setMaxSize(44, 44);
        var row = new HBox(12, tile, new VBox(4,
                label(title, "auth-feature-title"), label(description, "auth-feature-copy")));
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static Region gap(double height) {
        var gap = new Region(); gap.setMinHeight(height); gap.setPrefHeight(height); return gap;
    }

    private VBox field(String title, TextField input, Node content) {
        var caption = label(title, "auth-field-label"); caption.setLabelFor(input);
        return new VBox(6, caption, content);
    }

    private StackPane passwordInput(PasswordField masked) {
        var visible = new TextField();
        visible.setId(masked.getId() + "-visible"); visible.setPromptText(masked.getPromptText());
        visible.getStyleClass().addAll("auth-input", "auth-password-input");
        masked.getStyleClass().add("auth-password-input");
        visible.textProperty().bindBidirectional(masked.textProperty());
        visible.setVisible(false); visible.setManaged(false);
        masked.setVisible(true); masked.setManaged(true);
        var toggle = new Button("Show"); toggle.getStyleClass().add("auth-password-toggle");
        toggle.setId(masked.getId() + "-toggle"); toggle.setAccessibleText("Show password");
        toggle.setOnAction(event -> {
            boolean show = !visible.isVisible();
            visible.setVisible(show); visible.setManaged(show);
            masked.setVisible(!show); masked.setManaged(!show);
            toggle.setText(show ? "Hide" : "Show");
            toggle.setAccessibleText(show ? "Hide password" : "Show password");
            TextField active = show ? visible : masked;
            active.requestFocus(); active.positionCaret(active.getLength());
        });
        var box = new StackPane(masked, visible, toggle);
        StackPane.setAlignment(toggle, Pos.CENTER_RIGHT); StackPane.setMargin(toggle, new Insets(0, 9, 0, 0));
        return box;
    }

    private void showForm(boolean register, String notice) {
        creating = register;
        password.clear(); confirmPassword.clear(); feedback.setText(notice);
        feedback.getStyleClass().setAll("auth-feedback", "auth-feedback-success");
        var title = label(register ? "Create your account" : "Welcome back.", "auth-title");
        title.setId("auth-title");
        var header = new VBox(7,
                label(register ? "GET STARTED" : "GOOD TO SEE YOU AGAIN", "auth-eyebrow"),
                title, label(register ? "Make a little space for your best work."
                        : "Sign in to pick up where you left off.", "auth-subtitle"));
        var fields = new VBox(12);
        if (register) fields.getChildren().add(field("Full name", name, name));
        fields.getChildren().add(field("Email address", email, email));
        var passwordField = field("Password", password, passwordInput(password));
        if (register) passwordField.getChildren().add(label("Use 8–128 characters.", "auth-password-hint"));
        fields.getChildren().add(passwordField);
        if (register) fields.getChildren().add(field("Confirm password", confirmPassword, passwordInput(confirmPassword)));
        submit = primary(register ? "Create account" : "Sign in", this::submit);
        submit.setId("auth-submit"); submit.setDefaultButton(true);
        submit.setMaxWidth(Double.MAX_VALUE); submit.getStyleClass().add("auth-submit");
        var change = new Hyperlink(register ? "Sign in" : "Create an account");
        change.setId("auth-switch"); change.getStyleClass().add("auth-switch");
        change.setOnAction(event -> showForm(!creating, ""));
        var footer = new HBox(5, label(register ? "Already have an account?" : "New to " + APPLICATION_NAME + "?", "auth-subtitle"), change);
        footer.setAlignment(Pos.CENTER);
        form.getChildren().setAll(header, gap(22), fields, feedback, submit, gap(22), footer);
    }

    private void error(String message, TextField field) {
        feedback.getStyleClass().setAll("auth-feedback", "auth-feedback-error");
        feedback.setText(message);
        if (field != null) field.requestFocus();
    }

    private void submit() {
        if (creating && name.getText().isBlank()) { error("Please enter your full name.", name); return; }
        if (email.getText().isBlank()) { error("Please enter your email address.", email); return; }
        if (password.getText().isEmpty()) { error("Please enter your password.", password); return; }
        if (creating && (password.getLength() < 8 || password.getLength() > 128)) {
            error("Use between 8 and 128 characters for your password.", password); return;
        }
        if (creating && !password.getText().equals(confirmPassword.getText())) {
            error("Your passwords do not match.", confirmPassword); return;
        }
        feedback.setText("");
        String address = email.getText().strip(), secret = password.getText();
        submit.setText(creating ? "Creating account…" : "Signing in…");
        if (creating) {
            var body = data("full_name", name.getText().strip(), "email", address, "password", secret);
            app.call(form, () -> app.api.post("/auth/register", body), result -> {
                email.setText(address); showForm(false, "Account created. Sign in to continue.");
            }, failure -> {
                submit.setText("Create account"); error(failure.getMessage(), null);
            });
        } else {
            app.call(form, () -> {
                var result = app.api.post("/auth/login", data("email", address, "password", secret));
                app.api.token = result.path("access_token").asText();
                try { return app.api.get("/auth/me"); }
                catch (Exception failure) { app.api.token = null; throw failure; }
            }, profile -> { app.user = profile; app.home(); }, failure -> {
                submit.setText("Sign in"); error(failure.getMessage(), null);
            });
        }
    }
}
