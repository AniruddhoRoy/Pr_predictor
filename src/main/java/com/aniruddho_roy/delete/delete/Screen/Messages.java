package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.api.AuthApi;
import com.aniruddho_roy.delete.delete.api.ConversationApi;
import com.aniruddho_roy.delete.delete.ui.*;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import static com.aniruddho_roy.delete.delete.additional.Constants.*;

public class Messages extends BaseScreen {
    private final ConversationApi api = new ConversationApi();
    private final String conversationId;
    private final String chatName;
    private final boolean projectChat;
    private String currentUserId;
    private final VBox rows = new VBox(10);
    private final ScrollPane scroll = new ScrollPane(rows);
    private final TextArea draft = new TextArea();
    private final Label status = new Label();
    private int offset;
    private final ActionButton older = new ActionButton("Older", () -> load(offset + PAGE_SIZE), false);
    private final ActionButton newer = new ActionButton("Newer", () -> load(Math.max(0, offset - PAGE_SIZE)), false);

    public Messages(Navigator navigator) {
        this(navigator, null, null);
    }

    public Messages(Navigator navigator, String userId, String fullName) {
        this(navigator, userId, fullName, false);
    }

    public static Messages forProject(Navigator navigator, String projectId, String projectName) {
        return new Messages(navigator, projectId, projectName, true);
    }

    private Messages(Navigator navigator, String conversationId, String chatName, boolean projectChat) {
        super(navigator);
        this.conversationId = conversationId;
        this.chatName = chatName;
        this.projectChat = projectChat;
        if (projectChat) ((Sidebar) getLeft()).setActive("Projects");

        Label title = new Label(conversationId == null ? "Messages" : chatName);
        if (projectChat) title.setText(chatName + " · Messages");
        title.setStyle("-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("text") + ";");
        title.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(title, Priority.ALWAYS);
        ActionButton refresh = new ActionButton("Refresh", () -> load(offset), false);
        refresh.setId("messages-refresh");
        HBox header = new HBox(8, title, refresh);
        header.setAlignment(Pos.CENTER_LEFT);

        rows.setId("messages-list");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background: " + COLORS.get("surface") + ";");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        Card card = new Card();
        card.getChildren().add(scroll);
        VBox.setVgrow(card, Priority.ALWAYS);
        if (conversationId == null) {
            ActionButton start = new ActionButton("New message", navigator::loadPeopleScreen, true);
            start.setId("messages-new");
            header.getChildren().add(start);
        } else {
            ActionButton back = projectChat
                    ? new ActionButton("Back to project", () -> navigator.loadProjectDetailsScreen(conversationId), false)
                    : new ActionButton("All conversations", navigator::loadMessagesScreen, false);
            back.setId("messages-back");
            older.setId("messages-older");
            newer.setId("messages-newer");
            older.setDisable(true);
            newer.setDisable(true);
            header.getChildren().addAll(back, older, newer);
            draft.setId("messages-draft");
            draft.setPromptText("Write a message");
            draft.setPrefRowCount(2);
            draft.setWrapText(true);
            ActionButton send = new ActionButton("Send", this::send, true);
            send.setId("messages-send");
            HBox composer = new HBox(8, draft, send);
            composer.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(draft, Priority.ALWAYS);
            card.getChildren().add(composer);
        }
        status.setId("messages-status");
        status.setWrapText(true);
        status.setStyle("-fx-text-fill: " + COLORS.get("error") + ";");
        status.managedProperty().bind(status.visibleProperty());
        status.setVisible(false);
        VBox page = new VBox(14, header, status, card);
        page.setPadding(new Insets(28));
        setCenter(page);

        load(0);
    }

    private void load(int pageOffset) {
        try {
            JsonNode data;
            if (conversationId == null) {
                data = api.listConversations().path("users");
            } else if (projectChat) {
                if (currentUserId == null) currentUserId = new AuthApi().getProfile().required("id").asText();
                data = api.listProjectMessages(conversationId, PAGE_SIZE + 1, pageOffset);
            } else {
                data = api.listDirectMessages(conversationId, PAGE_SIZE + 1, pageOffset);
            }
            render(data, pageOffset);
        } catch (Exception error) {
            showError(error);
        }
    }

    private void render(JsonNode data, int pageOffset) {
        boolean atBottom = rows.getChildren().isEmpty() || offset != pageOffset || scroll.getVvalue() >= 0.98;
        offset = pageOffset;
        status.setVisible(false);
        rows.getChildren().clear();
        if (conversationId == null) {
            for (JsonNode user : data) {
                String name = user.path("full_name").asText();
                ActionButton open = new ActionButton("Open", () ->
                        navigator.loadMessagesScreen(user.path("id").asText(), name), false);
                rows.getChildren().add(new InfoRow(initial(name), name,
                        user.path("last_message_at").asText().replace('T', ' '), open));
            }
            if (data.isEmpty()) rows.getChildren().add(new Label("No conversations yet."));
        } else {
            // The API returns the newest page in chronological order, so the extra oldest row is first.
            older.setDisable(data.size() <= PAGE_SIZE);
            newer.setDisable(offset == 0);
            for (int i = Math.max(0, data.size() - PAGE_SIZE); i < data.size(); i++)
                rows.getChildren().add(bubble(data.get(i)));
            if (data.isEmpty()) rows.getChildren().add(new Label("No messages yet."));
            if (atBottom) Platform.runLater(() -> scroll.setVvalue(1));
        }
    }

    private String initial(String name) {
        return name.isBlank() ? "?" : name.substring(0, 1).toUpperCase();
    }

    private HBox bubble(JsonNode message) {
        String senderId = message.path("sender_id").asText();
        boolean mine = projectChat ? senderId.equals(currentUserId) : !senderId.equals(conversationId);
        String sender = mine ? "You" : message.path("sender_name").asText(projectChat ? "Member" : chatName);
        Label author = new Label(sender + "   " + message.path("created_at").asText().replace('T', ' '));
        author.setStyle("-fx-font-size: 11; -fx-text-fill: " + COLORS.get("muted") + ";");
        Label body = new Label(message.path("body").asText());
        body.setWrapText(true);
        VBox bubble = new VBox(4, author, body);
        bubble.getStyleClass().add("message-bubble");
        bubble.setMaxWidth(MESSAGE_BUBBLE_MAX_WIDTH);
        bubble.setStyle("-fx-padding: 10; -fx-background-radius: 10; -fx-background-color: "
                + COLORS.get(mine ? "primary-soft" : "surface-alt") + ";");
        if (mine) {
            Hyperlink edit = new Hyperlink("Edit");
            Hyperlink remove = new Hyperlink("Delete");
            edit.setOnAction(event -> edit(message));
            remove.setOnAction(event -> delete(message));
            bubble.getChildren().add(new HBox(6, edit, remove));
        }
        HBox line = new HBox(bubble);
        line.setAlignment(mine ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        return line;
    }

    private void send() {
        String text = draft.getText().strip();
        if (text.isEmpty()) return;
        try {
            if (projectChat) api.sendProjectMessage(conversationId, text);
            else api.sendDirectMessage(conversationId, text);
            reloadChat();
        } catch (Exception error) {
            showError(error);
        }
    }

    private void edit(JsonNode message) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(getScene().getWindow());
        dialog.setTitle("Edit message");
        TextArea editor = new TextArea(message.path("body").asText());
        editor.setWrapText(true);
        editor.setPrefRowCount(3);
        editor.setId("messages-edit");
        dialog.getDialogPane().setContent(editor);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.getDialogPane().lookupButton(ButtonType.OK).addEventFilter(ActionEvent.ACTION, event -> {
            try {
                api.editMessage(message.path("id").asText(), editor.getText().strip());
            } catch (Exception error) {
                dialog.setHeaderText(error.getMessage());
                event.consume();
            }
        });
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK)
            reloadChat();
    }

    private void delete(JsonNode message) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete this message?", ButtonType.OK, ButtonType.CANCEL);
        confirm.initOwner(getScene().getWindow());
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        try {
            api.deleteMessage(message.path("id").asText());
            reloadChat();
        } catch (Exception error) {
            showError(error);
        }
    }

    private void reloadChat() {
        if (projectChat) navigator.loadProjectMessagesScreen(conversationId, chatName);
        else navigator.loadMessagesScreen(conversationId, chatName);
    }

    private void showError(Throwable error) {
        String reason = error.getMessage();
        status.setText(reason == null || reason.isBlank() ? "Could not complete the request." : reason);
        status.setVisible(true);
    }
}
