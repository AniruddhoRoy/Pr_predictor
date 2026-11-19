package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import javafx.scene.layout.*;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.additional.Constants.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class CreditsPage extends VBox {
    public CreditsPage(Main app) {
        var plans = table("Plan", "name", "Credits", "added_limits", "Price", "cost", "Currency", "currency");
        var purchases = table("Purchased", "purchased_at", "Amount", "amount_paid", "Currency", "currency", "Status", "status");
        Runnable reload = () -> {
            app.call(plans, () -> app.api.get("/plan"), n -> {
                var active = JSON.createArrayNode();
                n.forEach(row -> { if (text(row, "status").equals("active")) active.add(row); });
                rows(plans, active);
            });
            app.call(purchases, () -> app.api.get("/plan/purchases"), n -> rows(purchases, n));
            app.refreshCredits();
        };
        getChildren().add(page("AI credits", "System models use " + SHARED_MODEL_CREDIT_COST + " credits per PR analysis or SQL generation. Personal models use 0 app credits.",
                label("Plans", "heading"),
                label("Purchases currently add credits immediately; no payment provider is connected.", "muted"),
                plans, bar(primary("Purchase selected plan", () -> {
                    var plan = selected(plans);
                    if (plan == null || !confirm("Add " + text(plan, "added_limits") + " credits with " + text(plan, "name") + "?")) return;
                    app.call(this, () -> app.api.post("/plan/" + id(plan) + "/purchase", null), n -> reload.run());
                }), button("Redeem a code", () -> {
                    var f = new Form("Redeem code"); f.text("code", "Gift code", "", true);
                    f.show().ifPresent(d -> app.call(this, () -> app.api.post("/redeem/use", d),
                            n -> { info("Code redeemed", text(n, "added_limits") + " credits added."); reload.run(); }));
                }), button("Refresh", reload)),
                label("Purchase history", "heading"), purchases));
        reload.run();
    }
}
