package com.aniruddho_roy.delete.delete.ui;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;

public class InfoRow extends HBox {
    public InfoRow(String initials, String title, String subtitle, Node trailing) {
        setSpacing(12);
        setAlignment(Pos.CENTER_LEFT);
        setMinWidth(0);

        Label avatar = new Label(initials);
        avatar.setMinSize(36, 36);
        avatar.setPrefSize(36, 36);
        avatar.setMaxSize(36, 36);
        avatar.setAlignment(Pos.CENTER);
        avatar.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-background-radius: 10;"
                + "-fx-text-fill: " + COLORS.get("primary") + ";"
                + "-fx-background-color: " + COLORS.get("primary-soft") + ";");

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: "
                + COLORS.get("text") + ";");
        Label subtitleLabel = new Label(subtitle);
        subtitleLabel.setWrapText(true);
        subtitleLabel.setStyle("-fx-font-size: 11; -fx-text-fill: " + COLORS.get("muted") + ";");
        VBox details = new VBox(4, titleLabel, subtitleLabel);
        details.setMinWidth(0);
        HBox.setHgrow(details, Priority.ALWAYS);

        getChildren().addAll(avatar, details);
        if (trailing != null) {
            getChildren().add(trailing);
        }
    }
}
