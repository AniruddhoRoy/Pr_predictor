package com.aniruddho_roy.delete.delete.Screen;

import com.fasterxml.jackson.databind.JsonNode;
import com.aniruddho_roy.delete.delete.Main;
import com.aniruddho_roy.delete.delete.additional.Theme;
import javafx.beans.binding.Bindings;
import javafx.geometry.Pos;
import java.time.*;
import java.time.format.DateTimeFormatter;
import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.geometry.Insets;
import javafx.util.StringConverter;
import java.util.*;
import java.util.function.Supplier;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.additional.Constants.*;

public class Ui {
    public static javafx.stage.Window owner;
    public static void decorate(Dialog<?> dialog) {
        if (owner != null) dialog.initOwner(owner);
        dialog.getDialogPane().getStylesheets().add(Theme.STYLESHEET);
    }
    public static Label label(String text, String style) {
        var label = new Label(text); label.setWrapText(true); label.getStyleClass().add(style); return label;
    }
    public static Button button(String text, Runnable action) {
        var b = new Button(text); b.setOnAction(e -> action.run()); return b;
    }
    public static Button primary(String text, Runnable action) {
        var b = button(text, action); b.getStyleClass().add("primary"); return b;
    }
    public static FlowPane bar(Node... nodes) { return new FlowPane(10, 10, nodes); }
    public static VBox page(String title, String subtitle, Node... nodes) {
        var box = new VBox(16, label(title, "title"), label(subtitle, "muted"));
        box.getChildren().addAll(nodes); box.setPadding(new Insets(24)); return box;
    }
    public static ScrollPane scroll(Node content) {
        var scroll = new ScrollPane(content); scroll.setFitToWidth(true); return scroll;
    }
    public static TableView<JsonNode> table(String... columns) {
        var table = new TableView<JsonNode>();
        table.setPlaceholder(label("No items to show yet.", "muted"));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPrefHeight(300);
        for (int i = 0; i < columns.length; i += 2) {
            String key = columns[i + 1];
            var column = new TableColumn<JsonNode, String>(columns[i]);
            column.setCellValueFactory(row -> new SimpleStringProperty(display(row.getValue(), key)));
            column.setMinWidth(95); table.getColumns().add(column);
        }
        return table;
    }
    public static void rows(TableView<JsonNode> table, JsonNode rows) {
        String selected = id(table.getSelectionModel().getSelectedItem());
        table.getItems().clear();
        if (rows.isArray()) rows.forEach(table.getItems()::add);
        table.getItems().stream().filter(n -> id(n).equals(selected)).findFirst()
                .ifPresent(table.getSelectionModel()::select);
    }
    public static JsonNode selected(TableView<JsonNode> table) {
        var item = table.getSelectionModel().getSelectedItem();
        if (item == null) info("Select an item", "Choose a row first.");
        return item;
    }
    public static void info(String title, String text) {
        var alert = new Alert(Alert.AlertType.INFORMATION, text, ButtonType.OK);
        decorate(alert); alert.setTitle(title); alert.setHeaderText(null); alert.showAndWait();
    }
    public static boolean confirm(String text) {
        var alert = new Alert(Alert.AlertType.CONFIRMATION, text, ButtonType.CANCEL, ButtonType.OK);
        decorate(alert); alert.setTitle("Confirm"); alert.setHeaderText(null);
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }
    public static void detail(String title, String text) {
        var area = new TextArea(text); area.setEditable(false); area.setWrapText(true);
        area.setPrefSize(760, 450);
        var dialog = new Dialog<Void>(); decorate(dialog); dialog.setTitle(title);
        dialog.getDialogPane().setContent(area); dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.setResizable(true); dialog.showAndWait();
    }
    public static ComboBox<JsonNode> choices(JsonNode values, String label, boolean empty) {
        var combo = new ComboBox<JsonNode>(); combo.setMaxWidth(Double.MAX_VALUE);
        if (empty) combo.getItems().add(null);
        if (values != null && values.isArray()) values.forEach(combo.getItems()::add);
        combo.setConverter(new StringConverter<>() {
            public String toString(JsonNode n) {
                if (n == null) return "None";
                String value = label.equals("model") ? modelName(n) : text(n, label);
                if (label.equals("model")) value += n.path("is_shared").asBoolean() ? " · " + SHARED_MODEL_CREDIT_COST + " credits" : " · 0 credits";
                return value;
            }
            public JsonNode fromString(String s) { return null; }
        });
        combo.getSelectionModel().selectFirst(); return combo;
    }

    public static String modelName(JsonNode model) {
        return text(model, "name").isBlank() ? text(model, "model") : text(model, "name");
    }
    public static VBox card(Node... content) {
        var box = new VBox(12, content); box.setPadding(new Insets(20)); box.getStyleClass().add("card"); return box;
    }
    public static VBox card(String title, String description, Node... content) {
        var box = card(label(title, "heading"), label(description, "muted"));
        box.getChildren().addAll(content); return box;
    }
    public static Label avatar(String name) {
        var result = label(name == null || name.isBlank() ? "?" : name.strip().substring(0, 1).toUpperCase(), "avatar");
        result.setMinSize(40, 40); result.setMaxSize(40, 40); return result;
    }
    public static String when(String value) {
        if (value == null || value.isBlank()) return "";
        try {
            var time = LocalDateTime.parse(value).atZone(ZoneOffset.UTC).withZoneSameInstant(ZoneId.systemDefault());
            return time.format(DateTimeFormatter.ofPattern("MMM d · h:mm a"));
        } catch (java.time.format.DateTimeParseException ignored) { return value; }
    }
    private static String display(JsonNode row, String key) {
        var value = row.path(key);
        if (value.isBoolean()) return key.equals("is_active") ? (value.asBoolean() ? "Active" : "Inactive") : (value.asBoolean() ? "Yes" : "No");
        if (value.isArray()) {
            var parts = new ArrayList<String>(); value.forEach(item -> parts.add(item.asText())); return String.join(" · ", parts);
        }
        return key.endsWith("_at") ? when(text(row, key)) : text(row, key);
    }
    public static void warning(String title, String text) {
        var alert = new Alert(Alert.AlertType.WARNING, text, ButtonType.OK);
        decorate(alert); alert.setTitle(title); alert.setHeaderText(title); alert.showAndWait();
    }
    public static ListView<JsonNode> messageList(Main app, String bodyKey) {
        var list = new ListView<JsonNode>();
        list.getStyleClass().add("message-list"); list.setPrefHeight(350);
        list.setPlaceholder(label("No messages yet. Start the conversation below.", "muted"));
        list.setCellFactory(view -> new ListCell<>() {
            @Override protected void updateItem(JsonNode message, boolean empty) {
                super.updateItem(message, empty); setText(null);
                if (empty || message == null) { setGraphic(null); return; }
                boolean mine = text(message, "sender_id").equals(app.userId());
                var body = label(text(message, bodyKey), "message-body"); body.setMinWidth(0);
                var meta = label(when(text(message, "created_at")) + (text(message, "edited_at").isBlank() ? "" : " · edited"), "message-time");
                var bubble = new VBox(5, label(mine ? "You" : text(message, "sender_name"), "message-sender"), body, meta);
                bubble.getStyleClass().add("message-bubble");
                if (mine) bubble.getStyleClass().add("mine");
                bubble.setMinWidth(0);
                bubble.maxWidthProperty().bind(Bindings.max(100, Bindings.min(MESSAGE_BUBBLE_MAX_WIDTH, list.widthProperty().subtract(65))));
                var row = new HBox(bubble); row.setAlignment(mine ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
                setGraphic(row);
            }
        });
        return list;
    }
    public static boolean rows(ListView<JsonNode> list, JsonNode values) {
        var items = new ArrayList<JsonNode>(); if (values.isArray()) values.forEach(items::add);
        if (items.equals(list.getItems())) return false;
        String selected = id(list.getSelectionModel().getSelectedItem());
        list.getItems().setAll(items);
        items.stream().filter(item -> id(item).equals(selected)).findFirst().ifPresent(list.getSelectionModel()::select);
        return true;
    }
    public static JsonNode selected(ListView<JsonNode> list) {
        var item = list.getSelectionModel().getSelectedItem();
        if (item == null) info("Select a message", "Choose a message first.");
        return item;
    }

    public static class Form {
        final Dialog<ObjectNode> dialog = new Dialog<>();
        final VBox box = new VBox(10);
        final LinkedHashMap<String, Supplier<Object>> values = new LinkedHashMap<>();
        final List<TextInputControl> required = new ArrayList<>();
        public Form(String title) {
            decorate(dialog); dialog.setTitle(title); dialog.setResizable(true);
            box.setPadding(new Insets(16)); box.setPrefWidth(460);
            var scroll = Ui.scroll(box); scroll.setMaxHeight(600);
            dialog.getDialogPane().setContent(scroll);
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);
            dialog.getDialogPane().lookupButton(ButtonType.OK).addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
                if (required.stream().anyMatch(t -> t.getText().isBlank())) {
                    Ui.info("Missing information", "Fill in the required fields (*)."); e.consume();
                }
            });
            dialog.setResultConverter(b -> {
                if (b != ButtonType.OK) return null;
                var result = data(); values.forEach((key, value) -> result.set(key, JSON.valueToTree(value.get())));
                return result;
            });
        }
        public TextField text(String key, String label, String value, boolean needed) {
            var input = new TextField(value);
            add(key, label + (needed ? " *" : ""), input, () -> input.getText().strip());
            if (needed) required.add(input); return input;
        }
        public PasswordField password(String key, String label, boolean keepBlank) {
            var input = new PasswordField();
            add(key, label, input, () -> keepBlank && input.getText().isEmpty() ? null : input.getText());
            return input;
        }
        public TextArea area(String key, String label, String value, boolean needed) {
            var input = new TextArea(value); input.setWrapText(true); input.setPrefRowCount(4);
            add(key, label + (needed ? " *" : ""), input, input::getText);
            if (needed) required.add(input); return input;
        }
        public void choice(String key, String label, String value, String... options) {
            var input = new ComboBox<String>(FXCollections.observableArrayList(options));
            input.setValue(value); input.setMaxWidth(Double.MAX_VALUE);
            add(key, label, input, input::getValue);
        }
        public void choice(String key, String label, JsonNode options, String display, String current, boolean empty) {
            var input = choices(options, display, empty);
            input.getItems().stream().filter(n -> n != null && id(n).equals(current)).findFirst().ifPresent(input::setValue);
            add(key, label, input, () -> input.getValue() == null ? null : id(input.getValue()));
        }
        public void number(String key, String label, int value, int min, int max) {
            var input = new TextField(Integer.toString(value));
            var invalid = Bindings.createBooleanBinding(() -> {
                try {
                    int number = Integer.parseInt(input.getText().strip());
                    return number < min || number > max;
                } catch (NumberFormatException error) { return true; }
            }, input.textProperty());
            add(key, label, input, () -> Integer.parseInt(input.getText().strip()));
            var hint = Ui.label("Enter a whole number from " + min + " to " + max + ".", "error-text");
            hint.visibleProperty().bind(invalid); hint.managedProperty().bind(invalid);
            box.getChildren().add(hint);
            dialog.getDialogPane().lookupButton(ButtonType.OK).disableProperty().bind(invalid);
        }
        public void check(String key, String label, boolean value) {
            var input = new CheckBox(label); input.setSelected(value);
            add(key, "", input, input::isSelected);
        }
        public void date(String key, String label, String value) {
            var input = new DatePicker(value.isBlank() ? null : java.time.LocalDate.parse(value));
            add(key, label, input, () -> input.getValue() == null ? null : input.getValue().toString());
        }
        public void add(String key, String label, Node input, Supplier<Object> value) {
            input.setId(key);
            if (!label.isEmpty()) {
                var caption = new Label(label); caption.setLabelFor(input); box.getChildren().add(caption);
            }
            box.getChildren().add(input); values.put(key, value);
        }
        public void note(String text) { box.getChildren().add(Ui.label(text, "muted")); }
        public Optional<ObjectNode> show() { return dialog.showAndWait(); }
    }
}
