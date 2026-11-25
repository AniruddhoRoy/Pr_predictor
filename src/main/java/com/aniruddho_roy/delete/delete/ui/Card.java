package com.aniruddho_roy.delete.delete.ui;

import javafx.geometry.Insets;
import javafx.scene.layout.VBox;

import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;

public class Card extends VBox {
    public Card() {
        setSpacing(16);
        setPadding(new Insets(20));
        setMinWidth(0);
        setMaxWidth(Double.MAX_VALUE);
        setStyle("-fx-background-color: " + COLORS.get("surface") + ";"
                + "-fx-background-radius: 16; -fx-border-radius: 16;"
                + "-fx-border-width: 1; -fx-border-color: " + COLORS.get("border") + ";");
    }
}
