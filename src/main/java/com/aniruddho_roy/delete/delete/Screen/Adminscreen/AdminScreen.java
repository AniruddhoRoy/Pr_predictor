package com.aniruddho_roy.delete.delete.Screen.Adminscreen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.ui.ActionButton;
import javafx.geometry.Insets;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

public class AdminScreen extends VBox {
    private final VBox content = new VBox();

    public AdminScreen(Navigator nav, String myId) {
        super(12);
        setPadding(new Insets(28));
        FlowPane menu = new FlowPane(8, 8);
        menu.getChildren().addAll(
                new ActionButton("Users", () -> open(new Users(myId)), false),
                new ActionButton("Plans", () -> open(new Plans()), false),
                new ActionButton("Redeem Codes", () -> open(new RedeemCodes()), false),
                new ActionButton("Prompts", () -> open(new Prompts()), false),
                new ActionButton("Shared Models", () -> open(new SharedModels(myId)), false),
                new ActionButton("Support Tickets", () -> open(new SupportTickets(nav)), false));
        getChildren().addAll(menu, content);
        open(new Users(myId));
    }

    private void open(AdminSection section) {
        content.getChildren().setAll(section);
        section.load();
    }
}
