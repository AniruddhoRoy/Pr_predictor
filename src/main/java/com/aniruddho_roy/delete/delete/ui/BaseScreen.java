package com.aniruddho_roy.delete.delete.ui;

import com.aniruddho_roy.delete.delete.Navigator;
import javafx.scene.layout.BorderPane;

import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;

public abstract class BaseScreen extends BorderPane {
    protected final Navigator navigator;

    public BaseScreen(Navigator navigator) {
        this.navigator = navigator;
        setStyle("-fx-background-color: " + COLORS.get("background") + "; -fx-font-family: 'Segoe UI';");
        Sidebar sidebar = new Sidebar(navigator);
        sidebar.setActive(getClass().getSimpleName());
        setLeft(sidebar);
    }
}
