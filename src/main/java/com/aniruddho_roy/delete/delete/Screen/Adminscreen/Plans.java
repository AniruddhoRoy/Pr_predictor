package com.aniruddho_roy.delete.delete.Screen.Adminscreen;

import com.aniruddho_roy.delete.delete.api.PlanApi;
import com.aniruddho_roy.delete.delete.ui.ActionButton;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.control.*;
import java.math.BigDecimal;

class Plans extends AdminSection {
    Plans() {
        super("Plans");
        actions.getChildren().add(new ActionButton("Create", () -> edit(NEW), true));
    }

    void list() throws Exception {
        for (JsonNode plan : new PlanApi().listPlans()) {
            String name = plan.path("name").asText();
            row(name, new ActionButton("Edit", () -> edit(plan), false),
                    deleteButton(name, () -> api.deletePlan(plan.required("id").asText())));
        }
    }

    private void edit(JsonNode plan) {
        startForm();
        TextField name = field("Plan name", plan.path("name").asText());
        TextField credits = field("Credits", plan.path("added_limits").asText("100"));
        TextField price = field("Price", plan.path("cost").asText("0"));
        TextField currency = field("Currency", plan.path("currency").asText("USD"));
        ComboBox<String> status = choice(plan.path("status").asText("active"), "active", "inactive");
        body.getChildren().addAll(new Label("Status"), status);
        formButtons(() -> {
            long amount = Long.parseLong(credits.getText().trim());
            BigDecimal cost = new BigDecimal(price.getText().trim());
            if (plan == NEW) api.createPlan(name.getText(), amount, cost, currency.getText(), status.getValue());
            else api.updatePlan(plan.required("id").asText(), name.getText(), amount, cost, currency.getText(), status.getValue());
        });
    }
}
