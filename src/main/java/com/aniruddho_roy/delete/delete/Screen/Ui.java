package com.aniruddho_roy.delete.delete.Screen;

import com.fasterxml.jackson.databind.JsonNode;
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
        dialog.getDialogPane().getStylesheets().add(Ui.class.getResource(LIGHT_STYLESHEET).toExternalForm());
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
        table.setPlaceholder(label("Nothing here yet.", "muted"));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPrefHeight(300);
        for (int i = 0; i < columns.length; i += 2) {
            String key = columns[i + 1];
            var column = new TableColumn<JsonNode, String>(columns[i]);
            column.setCellValueFactory(row -> new SimpleStringProperty(text(row.getValue(), key)));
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
                String value = text(n, label);
                if (label.equals("model")) value += n.path("is_shared").asBoolean() ? " · 3 credits" : " · your model";
                return value;
            }
            public JsonNode fromString(String s) { return null; }
        });
        combo.getSelectionModel().selectFirst(); return combo;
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
            var input = new Spinner<Integer>(min, max, value); input.setEditable(false);
            add(key, label, input, input::getValue);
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
        public Optional<ObjectNode> show() { return dialog.showAndWait(); }
    }
}
