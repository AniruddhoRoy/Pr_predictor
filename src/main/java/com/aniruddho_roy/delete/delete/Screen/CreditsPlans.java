package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.api.PlanApi;
import com.aniruddho_roy.delete.delete.api.RedeemApi;
import com.aniruddho_roy.delete.delete.api.UserApi;
import com.aniruddho_roy.delete.delete.ui.*;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.HashMap;
import java.util.Map;

import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;

public class CreditsPlans extends BaseScreen {
    private final PlanApi api = new PlanApi();
    private final Label balance = new Label();
    private final Label error = new Label();
    private final FormField code = new FormField("Gift code");
    private final VBox plans = new VBox(12);
    private final VBox purchases = new VBox(12);

    public CreditsPlans(Navigator navigator) {
        super(navigator);
        Label title = heading("Credits & plans", 26);
        ActionButton refresh = new ActionButton("Refresh", this::load, false);
        HBox header = new HBox(14, title, refresh);
        header.setAlignment(Pos.CENTER_LEFT);

        error.setWrapText(true);
        error.setStyle("-fx-text-fill: " + COLORS.get("error") + ";");
        error.managedProperty().bind(error.visibleProperty());
        error.setVisible(false);
        balance.setStyle("-fx-font-size: 22; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("primary") + ";");
        ActionButton redeem = new ActionButton("Redeem code", this::redeem, true);
        HBox gift = new HBox(10, code, redeem);
        gift.setAlignment(Pos.BOTTOM_LEFT);
        HBox.setHgrow(code, Priority.ALWAYS);

        Card wallet = new Card();
        wallet.getChildren().addAll(balance, gift);
        Card available = new Card();
        available.getChildren().addAll(heading("Available plans", 18), plans);
        Card history = new Card();
        history.getChildren().addAll(heading("Purchase history", 18), purchases);
        VBox page = new VBox(16, header, error, wallet, available, history);
        page.setPadding(new Insets(28));
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: " + COLORS.get("background") + ";");
        setCenter(scroll);
        load();
    }

    private void load() {
        try {
            balance.setText(new UserApi().myCredits().required("usage_limit").asText() + " AI credits");
            Map<String, String> names = new HashMap<>();
            JsonNode available = api.listPlans();
            plans.getChildren().clear();
            for (JsonNode plan : available) {
                names.put(plan.path("id").asText(), plan.path("name").asText());
                if (!"active".equals(plan.path("status").asText())) continue;
                String price = money(plan, "cost");
                plans.getChildren().add(new InfoRow("+", plan.path("name").asText(),
                        plan.path("added_limits").asText() + " AI credits · " + price,
                        new ActionButton("Buy plan", () -> buy(plan, price), false)));
            }
            if (plans.getChildren().isEmpty()) plans.getChildren().add(new Label("No active plans."));

            JsonNode history = api.listPurchases();
            purchases.getChildren().clear();
            for (JsonNode purchase : history) {
                String name = names.getOrDefault(purchase.path("plan_id").asText(""),
                        purchase.hasNonNull("plan_id") ? "Plan purchase" : "Deleted plan");
                purchases.getChildren().add(new InfoRow("✓", name,
                        purchase.path("purchased_at").asText().replace('T', ' ') + " · "
                                + purchase.path("status").asText(), new Label(money(purchase, "amount_paid"))));
            }
            if (history.isEmpty()) purchases.getChildren().add(new Label("No purchases yet."));
            error.setVisible(false);
        } catch (Exception failure) {
            showError(failure.getMessage());
        }
    }

    private void buy(JsonNode plan, String price) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Buy " + plan.path("name").asText() + " for " + price + " and add "
                        + plan.path("added_limits").asText() + " AI credits?", ButtonType.OK, ButtonType.CANCEL);
        confirm.setTitle("Buy plan");
        confirm.setHeaderText(null);
        confirm.initOwner(getScene().getWindow());
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        try {
            api.purchasePlan(plan.required("id").asText());
            navigator.loadCreditsPlansScreen();
        } catch (Exception failure) {
            showError(failure.getMessage());
        }
    }

    private void redeem() {
        String giftCode = code.getText().strip();
        if (giftCode.isEmpty()) {
            showError("Enter a gift code.");
            return;
        }
        try {
            new RedeemApi().redeemCode(giftCode);
            navigator.loadCreditsPlansScreen();
        } catch (Exception failure) {
            showError(failure.getMessage());
        }
    }

    private String money(JsonNode row, String amount) {
        return row.path("currency").asText() + " " + row.path(amount).asText();
    }

    private Label heading(String text, int size) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: " + size + "; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("text") + ";");
        return label;
    }

    private void showError(String message) {
        error.setText(message == null || message.isBlank() ? "Could not complete the request." : message);
        error.setVisible(true);
    }
}
