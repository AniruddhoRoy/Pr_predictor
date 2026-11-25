package com.aniruddho_roy.delete.delete.ui;

import javafx.scene.control.Label;

import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;

public class Badge extends Label {
    public Badge(String text, String tone) {
        super(text);
        setMinWidth(USE_PREF_SIZE);
        setStyle("-fx-font-size: 11; -fx-font-weight: 600; -fx-background-radius: 6;"
                + "-fx-padding: 4 8; -fx-text-fill: " + COLORS.get(tone) + ";"
                + "-fx-background-color: " + COLORS.get(tone + "-soft") + ";");
    }
}
