package com.aniruddho_roy.delete.delete.ui;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.storage.TokenStorage;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.aniruddho_roy.delete.delete.additional.Constants.*;

public class Sidebar extends VBox {
    private final Map<Button, String> links = new LinkedHashMap<>();
    private String activeScreen = "";

    public Sidebar(Navigator navigator) {
        setSpacing(8);
        setPadding(new Insets(22, 16, 22, 16));
        setMinWidth(SIDEBAR_WIDTH);
        setPrefWidth(SIDEBAR_WIDTH);
        setMaxWidth(SIDEBAR_WIDTH);
        setStyle("-fx-background-color: " + COLORS.get("surface") + ";"
                + "-fx-border-color: " + COLORS.get("border") + "; -fx-border-width: 0 1 0 0;");

        Label mark = new Label("P");
        mark.setMinSize(36, 36);
        mark.setAlignment(Pos.CENTER);
        mark.setStyle("-fx-background-color: " + COLORS.get("primary-soft") + ";"
                + "-fx-text-fill: " + COLORS.get("primary") + ";"
                + "-fx-background-radius: 11; -fx-font-size: 18; -fx-font-weight: bold;");
        Label title = new Label(APPLICATION_NAME);
        title.setStyle("-fx-text-fill: " + COLORS.get("text")
                + "; -fx-font-size: 16; -fx-font-weight: bold;");
        Label subtitle = new Label("Your project workspace");
        subtitle.setStyle("-fx-text-fill: " + COLORS.get("muted") + "; -fx-font-size: 10;");
        HBox branding = new HBox(10, mark, new VBox(2, title, subtitle));
        branding.setAlignment(Pos.CENTER_LEFT);
        VBox.setMargin(branding, new Insets(0, 0, 20, 0));

        Label section = new Label("WORKSPACE");
        section.setStyle("-fx-text-fill: " + COLORS.get("muted")
                + "; -fx-font-size: 10; -fx-font-weight: bold;");
        VBox.setMargin(section, new Insets(0, 0, 4, 12));
        getChildren().addAll(branding, section);

        addLink("Dashboard", "Dashboard", navigator::loadDashboardScreen);
        addLink("Account", "Account", navigator::loadAccountScreen);
        addLink("Projects", "Projects", navigator::loadProjectsScreen);
        addLink("Private Tasks", "PrivateTasks", navigator::loadPrivateTasksScreen);
        addLink("Messages", "Messages", navigator::loadMessagesScreen);
        addLink("AI Models", "AIModels", navigator::loadAIModelsScreen);
        addLink("Credits & Plans", "CreditsPlans", navigator::loadCreditsPlansScreen);
        addLink("People", "People", navigator::loadPeopleScreen);
        addLink("Support", "Support", navigator::loadSupportScreen);
//        addLink("Log Out", "Log Out", TokenStorage.clearToken());


        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Label footer = new Label("Your workspace, in one place.");
        footer.setStyle("-fx-text-fill: " + COLORS.get("muted") + "; -fx-font-size: 10;");
        getChildren().add(logoutButton(navigator));
        getChildren().addAll(spacer, footer);
    }

    public void setActive(String screenName) {
        activeScreen = screenName;
        links.keySet().forEach(this::styleLink);
    }

    private void addLink(String label, String screenName, Runnable action) {
        Button button = new Button(label);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setMinHeight(42);
        button.setPrefHeight(42);
        button.setAlignment(Pos.CENTER_LEFT);
        links.put(button, screenName);
        button.setOnAction(event -> action.run());
        button.hoverProperty().addListener((observable, oldValue, newValue) -> styleLink(button));
        button.focusedProperty().addListener((observable, oldValue, newValue) -> styleLink(button));
        styleLink(button);
        getChildren().add(button);
    }

    private void styleLink(Button button) {
        boolean active = links.get(button).equals(activeScreen);
        String background = active ? "primary-soft" : button.isHover() ? "surface-alt" : "surface";
        String text = active ? "primary" : "text";
        String border = button.isFocused() ? "primary" : "transparent";
        button.setStyle("-fx-background-color: " + COLORS.get(background) + ";"
                + "-fx-text-fill: " + COLORS.get(text) + ";"
                + "-fx-border-color: " + COLORS.get(border) + ";"
                + "-fx-background-radius: 10; -fx-border-radius: 10; -fx-border-width: 1;"
                + "-fx-padding: 0 14; -fx-font-size: 13; -fx-cursor: hand;"
                + "-fx-font-weight: " + (active ? "bold;" : "normal;"));
    }
    private Button logoutButton(Navigator navigator){
        Button button = new Button("log out");
        boolean active = false;
        String background = active ? "primary-soft" : button.isHover() ? "surface-alt" : "surface";
        String text = active ? "primary" : "text";
        String border = button.isFocused() ? "primary" : "transparent";
        button.setStyle("-fx-background-color: " + COLORS.get(background) + ";"
                + "-fx-text-fill: " + COLORS.get(text) + ";"
                + "-fx-border-color: " + COLORS.get(border) + ";"
                + "-fx-background-radius: 10; -fx-border-radius: 10; -fx-border-width: 1;"
                + "-fx-padding: 0 14; -fx-font-size: 13; -fx-cursor: hand;"
                + "-fx-font-weight: " + (active ? "bold;" : "normal;"));
        button.setOnAction(e->{
            try {
                TokenStorage.removeToken();
                navigator.loadAuthScreen();
            }catch (Exception ex){
                System.out.println("Error While removing tokens");
            }
        });
        return button;
    }
}
