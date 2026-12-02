package com.aniruddho_roy.delete.delete.Screen.Adminscreen;

import com.aniruddho_roy.delete.delete.ui.ActionButton;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.control.*;

class RedeemCodes extends AdminSection {
    RedeemCodes() {
        super("Redeem Codes");
        actions.getChildren().add(new ActionButton("Create", () -> edit(NEW), true));
    }

    void list() throws Exception {
        for (JsonNode code : api.listCodes()) {
            String name = code.path("code").asText();
            row(name + " · " + code.path("redemption_count").asInt() + "/" + code.path("max_redemptions").asInt() + " used",
                    new ActionButton("Edit", () -> edit(code), false),
                    deleteButton(name, () -> api.deleteCode(code.required("id").asText())));
        }
    }

    private void edit(JsonNode code) {
        startForm();
        TextField name = field("Redeem code", code.path("code").asText());
        TextField credits = field("Credits", code.path("added_limits").asText("100"));
        TextField purpose = field("Purpose", code.path("purpose").asText(""));
        TextField max = field("Maximum uses", code.path("max_redemptions").asText("1"));
        ComboBox<String> status = choice(code.path("status").asText("active"), "active", "inactive");
        body.getChildren().addAll(new Label("Status"), status);
        formButtons(() -> {
            long amount = Long.parseLong(credits.getText().trim());
            long uses = Long.parseLong(max.getText().trim());
            if (code == NEW) api.createCode(name.getText(), amount, purpose.getText(), status.getValue(), uses);
            else api.updateCode(code.required("id").asText(), name.getText(), amount, purpose.getText(), status.getValue(), uses);
        });
    }
}
