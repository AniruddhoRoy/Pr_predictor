package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class PullRequests extends VBox {
    private final Navigator navigator;

    public PullRequests(Navigator navigator) {
        this.navigator = navigator;
        setSpacing(12);
        setAlignment(Pos.CENTER);

        Label label = new Label("Pull Requests");
        Button dashboard = new Button("Dashboard");
        dashboard.setOnAction(event -> navigator.loadDashboardScreen());
        getChildren().addAll(label, dashboard);
    }
}
