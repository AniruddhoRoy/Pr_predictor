package com.aniruddho_roy.delete.delete.Screen.Adminscreen;

import com.aniruddho_roy.delete.delete.api.AdminApi;
import com.aniruddho_roy.delete.delete.ui.ActionButton;
import com.aniruddho_roy.delete.delete.ui.Card;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.MissingNode;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;

abstract class AdminSection extends Card {
    static final JsonNode NEW = MissingNode.getInstance();
    final AdminApi api = new AdminApi();
    final VBox body = new VBox(8);
    final HBox actions = new HBox(8);
    private final Label error = new Label();
    int offset;

    AdminSection(String title) {
        actions.managedProperty().bind(actions.visibleProperty());
        actions.getChildren().add(new ActionButton("Refresh", this::load, false));
        error.setStyle("-fx-text-fill: " + COLORS.get("error") + ";");
        error.setWrapText(true);
        error.managedProperty().bind(error.visibleProperty());
        getChildren().addAll(new Label(title), actions, error, body);
    }

    abstract void list() throws Exception;

    void load() {
        body.getChildren().clear();
        error.setVisible(false);
        actions.setVisible(true);
        try {
            list();
            if (body.getChildren().isEmpty()) body.getChildren().add(new Label("No records on this page."));
        } catch (Exception ex) {
            showError(ex);
        }
    }

    void startForm() {
        body.getChildren().clear();
        error.setVisible(false);
        actions.setVisible(false);
    }

    HBox row(String text, Node... buttons) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(label, Priority.ALWAYS);
        HBox line = new HBox(8, label);
        line.setAlignment(Pos.CENTER_LEFT);
        line.getChildren().addAll(buttons);
        body.getChildren().add(line);
        return line;
    }

    void pages(int count) {
        HBox bar = new HBox(8);
        if (offset > 0) bar.getChildren().add(new ActionButton("Previous", () -> { offset -= 50; load(); }, false));
        if (count > 50) bar.getChildren().add(new ActionButton("Next", () -> { offset += 50; load(); }, false));
        if (!bar.getChildren().isEmpty()) body.getChildren().add(bar);
    }

    TextField field(String label, String value) {
        TextField input = new TextField(value);
        body.getChildren().addAll(new Label(label), input);
        return input;
    }

    ComboBox<String> choice(String current, String... options) {
        ComboBox<String> input = new ComboBox<>();
        input.getItems().addAll(options);
        input.setValue(current);
        return input;
    }

    CheckBox check(String label, boolean selected) {
        CheckBox input = new CheckBox(label);
        input.setSelected(selected);
        body.getChildren().add(input);
        return input;
    }

    interface Change { void run() throws Exception; }

    void formButtons(Change change) {
        body.getChildren().add(new HBox(8, new ActionButton("Save", () -> save(change), true),
                new ActionButton("Cancel", this::load, false)));
    }

    void save(Change change) {
        try {
            change.run();
            load();
        } catch (Exception ex) {
            showError(ex);
        }
    }

    ActionButton deleteButton(String name, Change change) {
        return new ActionButton("Delete", () -> {
            Alert dialog = new Alert(Alert.AlertType.CONFIRMATION, "Delete " + name + "?", ButtonType.OK, ButtonType.CANCEL);
            dialog.initOwner(getScene().getWindow());
            if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) save(change);
        }, false);
    }

    private void showError(Exception ex) {
        error.setText(ex instanceof NumberFormatException ? "Enter a valid number." : ex.getMessage());
        error.setVisible(true);
    }
}
