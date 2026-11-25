package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.ui.BaseScreen;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

public class Projects extends BaseScreen {
    public Projects(Navigator navigator) {
        super(navigator);
        setCenter(new StackPane(new Label("Projects")));
    }
}
