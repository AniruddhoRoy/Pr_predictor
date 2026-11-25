package com.aniruddho_roy.delete.delete.ui;

import javafx.scene.Cursor;
import javafx.scene.control.Button;

import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;

public class ActionButton extends Button {
    public ActionButton(String text, Runnable action, boolean primary) {
        super(text);
        String background = COLORS.get(primary ? "primary" : "surface");
        String hoverBackground = COLORS.get(primary ? "primary-hover" : "surface-alt");
        String style = "-fx-background-radius: 10; -fx-border-radius: 10;"
                + "-fx-padding: 10 14; -fx-font-size: 12; -fx-font-weight: bold;"
                + "-fx-text-fill: " + COLORS.get(primary ? "on-primary" : "text") + ";"
                + "-fx-border-width: 1;";
        Runnable updateStyle = () -> setStyle(style
                + "-fx-background-color: " + (isHover() ? hoverBackground : background) + ";"
                + "-fx-border-color: " + COLORS.get(isFocused() ? "text" : primary ? "primary" : "border") + ";");
        updateStyle.run();
        setCursor(Cursor.HAND);
        hoverProperty().addListener((observable, oldValue, newValue) -> updateStyle.run());
        focusedProperty().addListener((observable, oldValue, newValue) -> updateStyle.run());
        setOnAction(event -> action.run());
    }
}
