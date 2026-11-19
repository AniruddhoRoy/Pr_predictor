package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import java.util.HashMap;
import java.util.Map;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.additional.Constants.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class MessageThread extends VBox {
    final Main app;
    final ListView<JsonNode> messages;
    final TextArea draft = new TextArea();
    final Label title = label("Select a conversation", "heading");
    final Label subtitle = label("Choose someone on the left, or start a new chat.", "muted");
    final Button send, edit, delete;
    final Map<String, String> drafts = new HashMap<>();
    String path;
    int offset;
    boolean scrollToLatest;
    Runnable onSent = () -> {};

    public MessageThread(Main app) {
        this.app = app; messages = messageList(app, "body");
        getStyleClass().add("card"); setPadding(new javafx.geometry.Insets(16)); setSpacing(12);
        setPrefHeight(520); messages.setMinHeight(120); VBox.setVgrow(messages, Priority.ALWAYS);
        draft.setPromptText("Write a message…"); draft.setWrapText(true); draft.setPrefRowCount(2);
        draft.setPrefHeight(76); draft.setMaxHeight(76);
        send = primary("Send", this::send);
        draft.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER && event.isControlDown()) { event.consume(); send(); }
        });
        var composer = new HBox(10, draft, send); HBox.setHgrow(draft, Priority.ALWAYS); composer.setAlignment(Pos.BOTTOM_RIGHT);
        edit = button("Edit my message", this::edit);
        delete = button("Delete my message", () -> {
            var message = mine();
            if (message != null && confirm("Delete this message?"))
                app.call(messages, () -> app.api.delete("/conversation/messages/" + id(message)), n -> refresh());
        });
        delete.getStyleClass().add("danger");
        messages.getSelectionModel().selectedItemProperty().addListener((o, old, selected) -> {
            boolean own = selected != null && text(selected, "sender_id").equals(app.userId());
            edit.setDisable(!own); delete.setDisable(!own);
        });
        edit.setDisable(true); delete.setDisable(true);
        var older = button("Older", () -> { if (messages.getItems().size() == PAGE_SIZE) { offset += PAGE_SIZE; refresh(); } });
        var newer = button("Newer", () -> { offset = Math.max(0, offset - PAGE_SIZE); scrollToLatest = offset == 0; refresh(); });
        getChildren().addAll(new VBox(3, title, subtitle), messages, composer,
                bar(edit, delete, older, newer), label("Ctrl + Enter to send · Select your own message to edit or delete it.", "caption"));
        draft.setDisable(true); send.setDisable(true);
    }
    void open(String nextPath, String name, String description) {
        if (java.util.Objects.equals(path, nextPath)) return;
        if (path != null) drafts.put(path, draft.getText());
        path = nextPath; offset = 0; scrollToLatest = true;
        messages.getProperties().remove("request"); messages.setDisable(false); messages.getItems().clear();
        draft.setText(path == null ? "" : drafts.getOrDefault(path, ""));
        title.setText(path == null ? "Select a conversation" : name);
        subtitle.setText(path == null ? "Choose someone on the left, or start a new chat." : description);
        draft.setDisable(path == null); send.setDisable(path == null);
        refresh();
    }
    void send() {
        if (path == null || draft.getText().isBlank() || send.isDisabled()) return;
        String current = path, body = draft.getText();
        app.call(send, () -> app.api.post(current, data("body", body)), n -> {
            if (body.equals(drafts.get(current))) drafts.remove(current);
            if (current.equals(path)) {
                if (draft.getText().equals(body)) draft.clear();
                offset = 0; scrollToLatest = true; refresh();
            }
            onSent.run();
        });
    }
    JsonNode mine() {
        var message = messages.getSelectionModel().getSelectedItem();
        return message != null && text(message, "sender_id").equals(app.userId()) ? message : null;
    }
    void edit() {
        var message = mine(); if (message == null) return;
        var form = new Form("Edit message"); form.area("body", "Message", text(message, "body"), true);
        form.show().ifPresent(data -> app.call(messages, () -> app.api.put("/conversation/messages/" + id(message), data), n -> refresh()));
    }
    boolean atBottom() {
        for (var node : messages.lookupAll(".scroll-bar"))
            if (node instanceof ScrollBar bar && bar.getOrientation() == Orientation.VERTICAL)
                return bar.getValue() >= bar.getMax() - 0.02;
        return true;
    }
    void refresh() {
        if (path == null || messages.isDisabled()) return;
        String current = path; int page = offset;
        boolean follow = page == 0 && (scrollToLatest || atBottom());
        app.call(messages, () -> app.api.get(current + "?limit=" + PAGE_SIZE + "&offset=" + page), n -> {
            if (!current.equals(path) || page != offset) return;
            boolean changed = rows(messages, n);
            if (follow && (changed || scrollToLatest) && !messages.getItems().isEmpty())
                Platform.runLater(() -> messages.scrollTo(messages.getItems().size() - 1));
            scrollToLatest = false;
        }, true);
    }
}
