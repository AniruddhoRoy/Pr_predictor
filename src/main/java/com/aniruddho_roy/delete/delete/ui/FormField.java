package com.aniruddho_roy.delete.delete.ui;

import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;

public class FormField extends VBox {
    private final TextField input;

    public FormField(String label) {
        this(label, false);
    }

    public FormField(String label, boolean isPassword) {
        super(6);

        Label title = new Label(label);
        title.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: " + COLORS.get("text") + ";");

        input = isPassword ? new PasswordField() : new TextField();
        input.setPromptText(label);
        input.setPrefHeight(42);
        input.setStyle(inputStyle(COLORS.get("input-border")));

        // highlight the border while typing
        input.focusedProperty().addListener((obs, was, focused) ->
                input.setStyle(inputStyle(focused ? COLORS.get("primary") : COLORS.get("input-border"))));

        getChildren().addAll(title, input);
    }

    private String inputStyle(String borderColor) {
        return "-fx-background-color: " + COLORS.get("surface") + ";"
                + "-fx-text-fill: " + COLORS.get("text") + ";"
                + "-fx-prompt-text-fill: " + COLORS.get("muted") + ";"
                + "-fx-border-color: " + borderColor + ";"
                + "-fx-border-width: 1.5;"
                + "-fx-border-radius: 10;"
                + "-fx-background-radius: 10;"
                + "-fx-padding: 0 12 0 12;";
    }

    public void setText(String value) {
        input.setText(value);
    }

    public String getText() {
        return input.getText();
    }
}