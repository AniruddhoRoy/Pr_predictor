package com.aniruddho_roy.delete.delete.Screen.Adminscreen;

import com.aniruddho_roy.delete.delete.ui.ActionButton;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.control.*;

class Prompts extends AdminSection {
    Prompts() {
        super("Prompts");
        actions.getChildren().add(new ActionButton("Create", () -> edit(NEW), true));
    }

    void list() throws Exception {
        for (JsonNode prompt : api.listPrompts())
            row(prompt.path("name").asText(), new ActionButton("Edit", () -> edit(prompt), false));
    }

    private void edit(JsonNode data) {
        startForm();
        TextField name = field("Name", data.path("name").asText());
        TextField description = field("Description", data.path("description").asText(""));
        ComboBox<String> type = choice(data.path("use_for").asText("SQL"), "SQL", "PR");
        TextArea prompt = new TextArea(data.path("prompt").asText());
        prompt.setWrapText(true);
        prompt.setPrefRowCount(5);
        body.getChildren().addAll(new Label("Type"), type, new Label("Prompt"), prompt);
        CheckBox active = check("Active", data.path("is_active").asBoolean(true));
        CheckBox use = check("In use", data.path("in_use").asBoolean());
        formButtons(() -> {
            if (data == NEW) api.createPrompt(name.getText(), prompt.getText(), type.getValue(),
                    description.getText(), active.isSelected(), use.isSelected());
            else api.updatePrompt(data.required("id").asText(), name.getText(), prompt.getText(), type.getValue(),
                    description.getText(), active.isSelected(), use.isSelected());
        });
    }
}
