package com.aniruddho_roy.delete.delete;

import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import static com.aniruddho_roy.delete.delete.additional.Constants.*;

public class Main extends Application {
    @Override
    public void start(Stage stage) {
        Button auth = new Button("Auth");
        Button dashboard = new Button("Dashboard");
        VBox home = new VBox(12, new Label("Home"), auth, dashboard);
        home.setAlignment(Pos.CENTER);
        Scene homeScene = new Scene(home);
        Navigator navigator = new Navigator(stage, homeScene);

        auth.setOnAction(event -> navigator.loadAuthScreen());
        dashboard.setOnAction(event -> navigator.loadDashboardScreen());

        stage.setTitle(APPLICATION_NAME);
        navigator.loadMainScreen();
        stage.setWidth(APPLICATION_WIDTH);
        stage.setHeight(APPLICATION_HEIGHT);
        stage.setResizable(false);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
