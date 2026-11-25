package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.ui.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;

import static com.aniruddho_roy.delete.delete.additional.Constants.*;

public class Dashboard extends BaseScreen {
    public Dashboard(Navigator navigator) {
        super(navigator);
        VBox page = new VBox(22);
        page.setPadding(new Insets(28));
        page.setStyle("-fx-background-color: " + COLORS.get("background") + ";");

        VBox heading = new VBox(6, text("Dashboard", 28, "text", true),
                text("Your projects, conversations and AI tools in one place.", 13, "muted", false));
        HBox.setHgrow(heading, Priority.ALWAYS);
        HBox header = new HBox(16, heading, new Badge("Sample data", "primary"));
        header.setAlignment(Pos.CENTER_LEFT);

        // Sample values for the design preview.
        GridPane stats = new GridPane();
        stats.setHgap(16);
        for (int i = 0; i < 4; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(25);
            stats.getColumnConstraints().add(column);
        }
        stats.add(new StatCard("Projects", "04", "Across your workspace"), 0, 0);
        stats.add(new StatCard("Private tasks", "12", "Your next steps, organized"), 1, 0);
        stats.add(new StatCard("AI credits", "120", SHARED_MODEL_CREDIT_COST + " credits per system request"), 2, 0);
        stats.add(new StatCard("AI models", "03", "Personal and shared models"), 3, 0);

        Card projects = new Card();
        VBox projectHeading = new VBox(4, text("Recent projects", 17, "text", true),
                text("A look at what you are building.", 12, "muted", false));
        projectHeading.setMinWidth(0);
        HBox.setHgrow(projectHeading, Priority.ALWAYS);
        HBox projectHeader = new HBox(12, projectHeading,
                new ActionButton("View all", navigator::loadProjectsScreen, false));
        projectHeader.setAlignment(Pos.CENTER_LEFT);
        projects.getChildren().addAll(projectHeader,
                new InfoRow("WP", "Workspace platform", "Frontend, backend and API", new Badge("8 tasks", "primary")),
                divider(),
                new InfoRow("CP", "Campus portal", "Academic tools for students", new Badge("5 tasks", "success")),
                divider(),
                new InfoRow("MT", "Mobile toolkit", "A simpler mobile experience", new Badge("3 tasks", "warning")));
        HBox.setHgrow(projects, Priority.ALWAYS);

        Card quickActions = new Card();
        quickActions.setMinWidth(260);
        quickActions.setPrefWidth(280);
        quickActions.setMaxWidth(280);
        quickActions.getChildren().addAll(text("Quick actions", 17, "text", true),
                text("Pick up where you left off.", 12, "muted", false),
                quickAction("Open private tasks", navigator::loadPrivateTasksScreen),
                quickAction("Browse AI models", navigator::loadAIModelsScreen),
                quickAction("Open messages", navigator::loadMessagesScreen));
        HBox workspace = new HBox(20, projects, quickActions);

        VBox creditText = new VBox(6, text("Make your AI credits go further", 16, "text", true),
                text("System models use " + SHARED_MODEL_CREDIT_COST
                        + " credits per request. Use your own model without spending credits.", 12, "muted", false));
        creditText.setMinWidth(0);
        HBox.setHgrow(creditText, Priority.ALWAYS);
        ActionButton models = new ActionButton("My AI models", navigator::loadAIModelsScreen, true);
        HBox creditGuide = new HBox(24, creditText, models);
        creditGuide.setAlignment(Pos.CENTER_LEFT);
        creditGuide.setPadding(new Insets(20));
        creditGuide.setStyle("-fx-background-color: " + COLORS.get("primary-soft") + "; -fx-background-radius: 16;");

        page.getChildren().addAll(header, stats, workspace, creditGuide);
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background: " + COLORS.get("background") + "; -fx-background-color: "
                + COLORS.get("background") + "; -fx-padding: 0; -fx-border-width: 0;");
        setCenter(scroll);
    }

    private ActionButton quickAction(String title, Runnable action) {
        ActionButton button = new ActionButton(title, action, false);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        return button;
    }

    private static Label text(String value, int size, String color, boolean bold) {
        Label label = new Label(value);
        label.setWrapText(true);
        label.setStyle("-fx-font-size: " + size + "px; -fx-text-fill: " + COLORS.get(color)
                + "; -fx-font-weight: " + (bold ? "bold" : "normal") + ";");
        return label;
    }

    private static Region divider() {
        Region line = new Region();
        line.setMinHeight(1);
        line.setMaxHeight(1);
        line.setStyle("-fx-background-color: " + COLORS.get("border") + ";");
        return line;
    }
}
