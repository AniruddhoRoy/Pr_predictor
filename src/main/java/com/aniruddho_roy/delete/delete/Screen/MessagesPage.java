package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class MessagesPage extends VBox {
    final Main app;
    final ListView<JsonNode> chats = new ListView<>();
    final MessageThread thread;
    final ListView<JsonNode> messages;
    final TextArea draft;

    public MessagesPage(Main app, JsonNode person) {
        this.app = app; thread = new MessageThread(app); messages = thread.messages; draft = thread.draft;
        chats.getStyleClass().add("chat-list"); chats.setPrefHeight(445);
        chats.setPlaceholder(label("Start a chat from People.", "muted"));
        chats.setCellFactory(list -> new ListCell<>() {
            @Override protected void updateItem(JsonNode chat, boolean empty) {
                super.updateItem(chat, empty); setText(null);
                if (empty || chat == null) { setGraphic(null); return; }
                var names = new VBox(4, label(text(chat, "full_name"), "chat-name"),
                        label(text(chat, "last_message_at").isBlank() ? "Start a conversation" : when(text(chat, "last_message_at")), "caption"));
                names.setPrefWidth(140); names.setMaxWidth(140);
                var row = new HBox(9, avatar(text(chat, "full_name")), names); row.setAlignment(Pos.CENTER_LEFT); setGraphic(row);
            }
        });
        chats.getSelectionModel().selectedItemProperty().addListener((o, old, chat) -> {
            if (chat != null) thread.open(chatPath(chat), text(chat, "full_name"), "One-to-one conversation · updates every 5 seconds");
        });
        thread.onSent = () -> loadChats(null);
        var contacts = card(label("Conversations", "heading"),
                bar(button("New chat", () -> app.navigate("People", () -> new DirectoryPage(app))), button("Refresh", () -> loadChats(null))), chats);
        contacts.setPrefWidth(240); contacts.setMinWidth(240); contacts.setMaxWidth(240);
        contacts.setPadding(new javafx.geometry.Insets(12));
        var split = new HBox(14, contacts, thread); HBox.setHgrow(thread, Priority.ALWAYS); thread.setMinWidth(0);
        getChildren().add(page("Messages", "Private conversations with your teammates. Project discussions live inside each project.", split));
        loadChats(person); app.poll(() -> { loadChats(null); thread.refresh(); });
    }
    static String chatPath(JsonNode person) { return "/conversation/users/" + id(person) + "/messages"; }
    String path() { return thread.path; }
    void loadChats(JsonNode person) {
        if (chats.isDisabled()) return;
        app.call(chats, () -> app.api.get("/conversation"), result -> {
            var values = JSON.createArrayNode(); result.path("users").forEach(values::add);
            var keep = person == null ? chats.getSelectionModel().getSelectedItem() : person;
            String wanted = keep == null ? "" : id(keep);
            if (keep != null && values.findValuesAsText("id").stream().noneMatch(wanted::equals)) values.add(keep);
            rows(chats, values);
            var selected = chats.getItems().stream().filter(chat -> id(chat).equals(wanted)).findFirst();
            if (selected.isPresent()) chats.getSelectionModel().select(selected.get());
            else if (chats.getSelectionModel().getSelectedItem() == null) chats.getSelectionModel().selectFirst();
        }, true);
    }
}
