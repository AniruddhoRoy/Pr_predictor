package com.aniruddho_roy.delete.delete;

import com.aniruddho_roy.delete.delete.storage.TokenStorage;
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
        Navigator navigator = new Navigator(stage, new Scene(new VBox()));
        stage.setTitle(APPLICATION_NAME);
        if(TokenStorage.hasToken()){
            navigator.loadDashboardScreen();
        }else{
            navigator.loadAuthScreen();
        }
        stage.setWidth(APPLICATION_WIDTH);
        stage.setHeight(APPLICATION_HEIGHT);
        stage.setResizable(false);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
