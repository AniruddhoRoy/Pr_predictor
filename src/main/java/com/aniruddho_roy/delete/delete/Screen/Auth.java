package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.storage.TokenStorage;
import com.aniruddho_roy.delete.delete.ui.ActionButton;

import com.aniruddho_roy.delete.delete.ui.FormField;
import com.aniruddho_roy.delete.delete.api.AuthApi;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import static com.aniruddho_roy.delete.delete.additional.Constants.*;
public class Auth extends StackPane {
    private final Navigator navigator;

    private final Label title = new Label();
    private final Label subtitle = new Label();
    private final Label message = new Label();

    private final FormField nameField = new FormField("Full name");
    private final FormField emailField = new FormField("Email");
    private final FormField passwordField = new FormField("Password", true);
    private final FormField confirmField = new FormField("Confirm password", true);

    private final Button submitButton = new Button();
    private final Label toggleText = new Label();
    private final Hyperlink toggleLink = new Hyperlink();

    private boolean loginMode = true;

    public Auth(Navigator navigator) {
        this.navigator = navigator;
        setPadding(new Insets(30));
        setStyle("-fx-font-family: 'Segoe UI'; -fx-background-color: " + COLORS.get("auth-wash") + ";");

        getChildren().add(buildCard());
        updateMode();
    }

    private VBox buildCard() {
        // brand badge (change the letter to your app's initial)
        Label badgeText = new Label("A");
        badgeText.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("primary") + ";");
        StackPane badge = new StackPane(badgeText);
        badge.setMinSize(52, 52);
        badge.setMaxSize(52, 52);
        badge.setStyle("-fx-background-color: " + COLORS.get("primary-soft") + "; -fx-background-radius: 16;");

        title.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("text") + ";");
        subtitle.setStyle("-fx-font-size: 13px; -fx-text-fill: " + COLORS.get("muted") + ";");
        VBox header = new VBox(4, title, subtitle);

        message.setWrapText(true);
        message.setMaxWidth(Double.MAX_VALUE);

        submitButton.setMaxWidth(Double.MAX_VALUE);
        submitButton.setPrefHeight(44);
        submitButton.setDefaultButton(true);
        styleButton(false);
        submitButton.setOnMouseEntered(e -> styleButton(true));
        submitButton.setOnMouseExited(e -> styleButton(false));
        submitButton.setOnAction(e -> handleSubmit());

        toggleText.setStyle("-fx-font-size: 13px; -fx-text-fill: " + COLORS.get("muted") + ";");
        toggleLink.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-underline: false;"
                + " -fx-border-color: transparent; -fx-padding: 0;"
                + " -fx-text-fill: " + COLORS.get("primary") + ";");
        toggleLink.setOnAction(e -> {
            loginMode = !loginMode;
            updateMode();
        });
        HBox toggleRow = new HBox(6, toggleText, toggleLink);
        toggleRow.setAlignment(Pos.CENTER);

        VBox card = new VBox(16, badge, header, nameField, emailField, passwordField,
                confirmField, message, submitButton, toggleRow);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(36));
        card.setMaxWidth(400);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        card.setStyle("-fx-background-color: " + COLORS.get("surface") + ";"
                + " -fx-background-radius: 18;"
                + " -fx-border-color: " + COLORS.get("border") + ";"
                + " -fx-border-radius: 18;"
                + " -fx-effect: dropshadow(gaussian, " + COLORS.get("auth-shadow") + ", 30, 0, 0, 8);");
        return card;
    }

    private void styleButton(boolean hover) {
        submitButton.setStyle("-fx-background-color: " + COLORS.get(hover ? "primary-hover" : "primary") + ";"
                + " -fx-text-fill: " + COLORS.get("on-primary") + ";"
                + " -fx-font-size: 14px; -fx-font-weight: bold;"
                + " -fx-background-radius: 10; -fx-cursor: hand;");
    }

    private void updateMode() {
        title.setText(loginMode ? "Welcome back" : "Create account");
        subtitle.setText(loginMode ? "Sign in to continue" : "Fill in your details to get started");
        submitButton.setText(loginMode ? "Login" : "Create account");
        toggleText.setText(loginMode ? "Don't have an account?" : "Already have an account?");
        toggleLink.setText(loginMode ? "Register" : "Login");

        nameField.setVisible(!loginMode);
        nameField.setManaged(!loginMode);
        confirmField.setVisible(!loginMode);
        confirmField.setManaged(!loginMode);

        showMessage("", false);
    }

    private void handleSubmit() {
        String email = emailField.getText().trim();
        String password = passwordField.getText();

        if (!email.matches("^[\\w.+-]+@[\\w-]+\\.[\\w.-]+$")) {
            showMessage("Please enter a valid email address.", true);
            return;
        }
        if (password.isEmpty()) {
            showMessage("Password is required.", true);
            return;
        }

        if (loginMode) {

            try {
                new AuthApi().login(email,password);

                if(TokenStorage.hasToken()){
                    navigator.loadDashboardScreen();
                }
                showMessage("Something broken with token", true);
                return;
            }catch (Exception e){
                showMessage(e.getMessage(), true);
                System.out.println(e.getMessage());
                return;
            }
        }

        if (nameField.getText().trim().isEmpty()) {
            showMessage("Please enter your name.", true);
        } else if (password.length() < 6) {
            showMessage("Password must be at least 6 characters.", true);
        } else if (!password.equals(confirmField.getText())) {
            showMessage("Passwords do not match.", true);
        } else {
            try {
                new AuthApi().register(nameField.getText().trim(),email,password);
            }catch (Exception e){
                showMessage(e.getMessage(),true);
                return;
            }
            loginMode = true;
            updateMode();
            showMessage("Account created! You can now log in.", false);
        }
    }

    private void showMessage(String text, boolean error) {
        boolean show = !text.isEmpty();
        message.setText(text);
        message.setStyle("-fx-font-size: 12px; -fx-padding: 10 12 10 12; -fx-background-radius: 8;"
                + " -fx-text-fill: " + COLORS.get(error ? "error" : "success") + ";"
                + " -fx-background-color: " + COLORS.get(error ? "error-soft" : "success-soft") + ";");
        message.setManaged(show);
        message.setVisible(show);
    }
}