package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.api.AuthApi;
import com.aniruddho_roy.delete.delete.api.UserApi;
import com.aniruddho_roy.delete.delete.ui.ActionButton;
import com.aniruddho_roy.delete.delete.ui.BaseScreen;
import com.aniruddho_roy.delete.delete.ui.Card;
import com.aniruddho_roy.delete.delete.ui.InfoRow;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;
import static com.aniruddho_roy.delete.delete.additional.Constants.PAGE_SIZE;

public class People extends BaseScreen {
    private final UserApi api = new UserApi();
    private final TextField search = new TextField();
    private final VBox rows = new VBox(14);
    private final Label error = new Label();
    private String myId;
    private String query = "";
    private int nextOffset;
    private final ActionButton more = new ActionButton("Load more", () -> load(query, nextOffset), false);

    public People(Navigator navigator) {
        super(navigator);
        Label title = new Label("People");
        title.setStyle("-fx-font-size: 28; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("text") + ";");
        search.setId("people-search");
        search.setPromptText("Search by name or email");
        search.setStyle("-fx-padding: 10 12; -fx-background-color: " + COLORS.get("surface")
                + "; -fx-text-fill: " + COLORS.get("text") + "; -fx-border-color: " + COLORS.get("border")
                + "; -fx-background-radius: 10; -fx-border-radius: 10;");
        search.setOnAction(event -> load(search.getText(), 0));
        ActionButton submit = new ActionButton("Search", () -> load(search.getText(), 0), true);
        submit.setId("people-submit");
        HBox.setHgrow(search, Priority.ALWAYS);

        error.setId("people-error");
        error.setStyle("-fx-text-fill: " + COLORS.get("error") + ";");
        error.setWrapText(true);
        error.managedProperty().bind(error.visibleProperty());
        rows.setId("people-results");
        more.setId("people-more");
        more.setVisible(false);
        more.managedProperty().bind(more.visibleProperty());

        ScrollPane scroll = new ScrollPane(rows);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: " + COLORS.get("transparent") + "; -fx-background: " + COLORS.get("surface") + ";");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        Card directory = new Card();
        directory.getChildren().addAll(new HBox(10, search, submit), error, scroll, more);
        VBox.setVgrow(directory, Priority.ALWAYS);
        VBox page = new VBox(16, title, directory);
        page.setPadding(new Insets(28));
        setCenter(page);
        load("", 0);
    }

    private void load(String searchText, int offset) {
        try {
            if (myId == null) myId = new AuthApi().getProfile().path("id").asText();
            JsonNode users = api.listUsers(searchText, PAGE_SIZE + 1, offset);
            if (offset == 0) rows.getChildren().clear();
            int count = Math.min(PAGE_SIZE, users.size());
            for (int i = 0; i < count; i++) {
                JsonNode user = users.get(i);
                String id = user.path("id").asText();
                String name = user.path("full_name").asText();
                rows.getChildren().add(new InfoRow(name.isBlank() ? "?" : name.substring(0, 1), name,
                        user.path("email").asText(), id.equals(myId) ? new Label("You") :
                        new ActionButton("Message", () -> navigator.loadMessagesScreen(id, name), false)));
            }
            if (rows.getChildren().isEmpty()) rows.getChildren().add(new Label("No people found."));
            query = searchText;
            nextOffset = offset + count;
            more.setVisible(users.size() > PAGE_SIZE);
            error.setVisible(false);
        } catch (Exception failure) {
            error.setText(failure.getMessage() == null ? "Could not load people." : failure.getMessage());
            error.setVisible(true);
        }
    }
}
