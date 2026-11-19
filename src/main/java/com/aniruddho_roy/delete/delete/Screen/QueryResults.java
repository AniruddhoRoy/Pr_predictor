package com.aniruddho_roy.delete.delete.Screen;

import com.fasterxml.jackson.databind.JsonNode;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class QueryResults {
    public static void show(JsonNode run) {
        if (!text(run, "status").equals("succeeded")) {
            detail("Query " + text(run, "status"), text(run, "error_message")); return;
        }
        var result = run.path("result_json");
        var table = new TableView<JsonNode>(); table.setPrefSize(780, 380);
        int index = 0;
        for (var name : result.path("columns")) {
            final int columnIndex = index++;
            var column = new TableColumn<JsonNode, String>(name.asText());
            column.setPrefWidth(150);
            column.setCellValueFactory(row -> {
                var value = row.getValue().path(columnIndex);
                return new SimpleStringProperty(value.isNull() ? "NULL" : value.isValueNode() ? value.asText() : value.toString());
            });
            table.getColumns().add(column);
        }
        result.path("rows").forEach(table.getItems()::add);
        var content = page("Query result", result.path("row_count").asInt() + " rows · "
                + result.path("affected_rows").asInt() + " affected rows"
                + (result.path("truncated").asBoolean() ? " · Showing the first 500 rows" : ""), table);
        var dialog = new Dialog<Void>(); decorate(dialog); dialog.setTitle("Query result"); dialog.setResizable(true);
        dialog.getDialogPane().setContent(content); dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }
    public static void schema(JsonNode schema) {
        var columns = table("Table", "table_name", "Column", "column_name", "Type", "column_type", "Nullable", "is_nullable", "Key", "column_key");
        rows(columns, schema.path("columns")); columns.setPrefSize(800, 400);
        var dialog = new Dialog<Void>(); decorate(dialog); dialog.setTitle("Schema · " + text(schema, "database")); dialog.setResizable(true);
        dialog.getDialogPane().setContent(columns); dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE); dialog.showAndWait();
    }
}
