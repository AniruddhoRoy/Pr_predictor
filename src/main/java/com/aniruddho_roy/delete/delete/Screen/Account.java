package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.storage.TokenStorage;
import java.io.IOException;
import com.aniruddho_roy.delete.delete.ui.ActionButton;
import com.aniruddho_roy.delete.delete.ui.BaseScreen;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;

public class Account extends BaseScreen {
    public Account(Navigator navigator) {
        super(navigator);
        Label status = new Label();
        status.setStyle("-fx-text-fill: " + COLORS.get("error") + ";");
        ActionButton signOut = new ActionButton("Sign out", () -> {
            TokenStorage.removeToken();
        }, false);
        signOut.setId("account-sign-out");
        VBox content = new VBox(16, new Label("Account"), signOut, status);
        content.setAlignment(Pos.CENTER);
        setCenter(content);
    }
}
