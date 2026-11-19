package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import javafx.scene.layout.VBox;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class AccountPage extends VBox {
    public AccountPage(Main app) {
        getChildren().add(page("My account", "Manage your profile and AI balance.",
                label(text(app.user, "full_name"), "heading"), label(text(app.user, "email"), "muted"),
                bar(button("Edit profile", () -> {
                    var f = new Form("Edit profile");
                    f.text("full_name", "Full name", text(app.user, "full_name"), true);
                    f.text("email", "Email", text(app.user, "email"), true);
                    f.show().ifPresent(d -> app.call(this, () -> app.api.put("/auth/me", d), n -> { app.user = n; app.home(); }));
                }), button("Change password", () -> {
                    var f = new Form("Change password");
                    f.password("current_password", "Current password", false);
                    f.password("new_password", "New password (at least 8 characters)", false);
                    f.show().ifPresent(d -> app.call(this, () -> app.api.post("/auth/change-password", d),
                            n -> info("Password updated", "Use the new password the next time you sign in.")));
                }), button("Refresh credits", app::refreshCredits))));
    }
}
