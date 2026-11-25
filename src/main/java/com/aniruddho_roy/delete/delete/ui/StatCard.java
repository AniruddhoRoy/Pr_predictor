package com.aniruddho_roy.delete.delete.ui;

import javafx.geometry.Insets;
import javafx.scene.control.Label;

import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;

public class StatCard extends Card {
    public StatCard(String title, String value, String note) {
        setSpacing(8);
        setPadding(new Insets(18));
        setMinHeight(126);

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 13; -fx-text-fill: " + COLORS.get("muted") + ";");
        Label valueLabel = new Label(value);
        valueLabel.setStyle("-fx-font-size: 30; -fx-font-weight: bold; -fx-text-fill: "
                + COLORS.get("text") + ";");
        Label noteLabel = new Label(note);
        noteLabel.setWrapText(true);
        noteLabel.setStyle("-fx-font-size: 11; -fx-text-fill: " + COLORS.get("muted") + ";");
        getChildren().addAll(titleLabel, valueLabel, noteLabel);
    }
}
