package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.additional.Constants.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class MessagesPage extends VBox {
    final Main app;
    final TableView<JsonNode> messages = table("From", "sender_name", "Message", "body", "Sent", "created_at", "Edited", "edited_at");
    final ComboBox<JsonNode> chats = choices(null, "label", false);
    final TextArea draft = new TextArea();
    int offset;
    public MessagesPage(Main app, JsonNode person) {
        this.app = app;
        draft.setPromptText("Write a message"); draft.setWrapText(true); draft.setPrefRowCount(3);
        chats.setPromptText("Choose a conversation");
        chats.valueProperty().addListener((o, old, value) -> { offset = 0; refresh(); });
        getChildren().add(page("Messages", "Direct and project conversations refresh every 5 seconds.",
                bar(chats, button("Refresh chats", () -> loadChats(null))), messages, draft,
                bar(primary("Send", () -> {
                    String path = path(); if (path == null || draft.getText().isBlank()) return;
                    String body = draft.getText();
                    app.call(draft, () -> app.api.post(path, data("body", body)), n -> {
                        draft.clear(); offset = 0; refresh();
                    });
                }), button("Read selected", () -> {
                    var m = selected(messages); if (m != null) detail(text(m, "sender_name"), text(m, "body"));
                }), button("Edit my message", () -> {
                    var m = mine(); if (m == null) return;
                    var f = new Form("Edit message"); f.area("body", "Message", text(m, "body"), true);
                    f.show().ifPresent(d -> app.call(messages, () -> app.api.put("/conversation/messages/" + id(m), d), n -> refresh()));
                }), button("Delete my message", () -> {
                    var m = mine(); if (m != null && confirm("Delete this message?"))
                        app.call(messages, () -> app.api.delete("/conversation/messages/" + id(m)), n -> refresh());
                }), button("Older", () -> { if (messages.getItems().size() == PAGE_SIZE) { offset += PAGE_SIZE; refresh(); } }),
                button("Newer", () -> { offset = Math.max(0, offset - PAGE_SIZE); refresh(); }))));
        loadChats(person); app.poll(this::refresh);
    }
    void loadChats(JsonNode person) {
        String previous = path();
        app.call(chats, () -> app.api.get("/conversation"), n -> {
            chats.getItems().clear();
            n.path("users").forEach(u -> chats.getItems().add(data("label", text(u, "full_name"), "path", "/conversation/users/" + id(u) + "/messages")));
            n.path("projects").forEach(p -> chats.getItems().add(data("label", "# " + text(p, "name"), "path", "/conversation/projects/" + id(p) + "/messages")));
            String wanted = person == null ? previous : "/conversation/users/" + id(person) + "/messages";
            if (person != null && chats.getItems().stream().noneMatch(c -> text(c, "path").equals(wanted)))
                chats.getItems().add(data("label", text(person, "full_name"), "path", wanted));
            var target = chats.getItems().stream().filter(c -> text(c, "path").equals(wanted)).findFirst();
            if (target.isPresent()) chats.setValue(target.get()); else chats.getSelectionModel().selectFirst();
        });
    }
    String path() { return chats.getValue() == null ? null : text(chats.getValue(), "path"); }
    JsonNode mine() {
        var m = selected(messages);
        if (m != null && !text(m, "sender_id").equals(app.userId())) {
            info("Your messages only", "You can edit or delete only messages you sent."); return null;
        }
        return m;
    }
    void refresh() {
        String current = path(); int page = offset;
        if (current == null) { messages.getItems().clear(); return; }
        if (messages.isDisabled()) return;
        app.call(messages, () -> app.api.get(current + "?limit=" + PAGE_SIZE + "&offset=" + page), n -> {
            if (current.equals(path()) && page == offset) rows(messages, n);
        });
    }
}
