package com.aniruddho_roy.delete.delete.ui;

import javafx.scene.Cursor;
import javafx.scene.control.Button;

import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;

public class ActionButton extends Button {
    public ActionButton(String text, Runnable action, boolean primary) {
        this(text, action, primary ? "primary" : "surface", COLORS.get(primary ? "primary-hover" : "surface-alt"),
                primary ? "on-primary" : "text", primary ? "primary" : "border");
    }

    public static ActionButton red(String text, Runnable action) {
        return new ActionButton(text, action, "error", "derive(" + COLORS.get("error") + ", -15%)", "on-primary", "error");
    }

    private ActionButton(String text, Runnable action, String background, String hoverBackground, String foreground, String border) {
        super(text);
        String style = "-fx-background-radius: 10; -fx-border-radius: 10;"
                + "-fx-padding: 10 14; -fx-font-size: 12; -fx-font-weight: bold;"
                + "-fx-text-fill: " + COLORS.get(foreground) + ";"
                + "-fx-border-width: 1;";
        Runnable updateStyle = () -> setStyle(style
                + "-fx-background-color: " + (isHover() ? hoverBackground : COLORS.get(background)) + ";"
                + "-fx-border-color: " + COLORS.get(isFocused() ? "text" : border) + ";");
        updateStyle.run();
        setCursor(Cursor.HAND);
        hoverProperty().addListener((observable, oldValue, newValue) -> updateStyle.run());
        focusedProperty().addListener((observable, oldValue, newValue) -> updateStyle.run());
        setOnAction(event -> action.run());
    }
}
