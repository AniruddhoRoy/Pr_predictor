package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.additional.Constants.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class SupportPage extends VBox {
    final Main app;
    final TableView<JsonNode> tickets = table("Subject", "subject", "Status", "status", "Updated", "updated_at");
    final TableView<JsonNode> messages = table("From", "sender_name", "Message", "message", "Sent", "created_at");
    final TextArea draft = new TextArea();
    int ticketOffset, messageOffset;
    public SupportPage(Main app) {
        this.app = app;
        draft.setPromptText("Reply to support"); draft.setPrefRowCount(2); draft.setWrapText(true);
        tickets.setPrefHeight(180); messages.setPrefHeight(220);
        tickets.getSelectionModel().selectedItemProperty().addListener((o, old, item) -> { messageOffset = 0; refreshMessages(); });
        getChildren().add(page("Support", "Open a ticket and follow replies. Messages refresh every 5 seconds.",
                bar(primary("New ticket", () -> {
                    var f = new Form("Contact support");
                    f.text("subject", "Subject", "", true); f.area("message", "How can we help?", "", true);
                    f.show().ifPresent(d -> app.call(tickets, () -> app.api.post("/support", d),
                            n -> { ticketOffset = 0; loadTickets(id(n)); }));
                }), button("Refresh tickets", () -> loadTickets(null)),
                button("Previous tickets", () -> { ticketOffset = Math.max(0, ticketOffset - PAGE_SIZE); loadTickets(null); }),
                button("Next tickets", () -> { if (tickets.getItems().size() == PAGE_SIZE) { ticketOffset += PAGE_SIZE; loadTickets(null); } })),
                tickets, messages, draft,
                bar(primary("Send reply", () -> {
                    var ticket = selected(tickets);
                    if (ticket == null || draft.getText().isBlank()) return;
                    if (text(ticket, "status").equals("closed")) { info("Ticket closed", "Support must reopen this ticket before you can reply."); return; }
                    String message = draft.getText();
                    app.call(draft, () -> app.api.post("/support/" + id(ticket) + "/messages", data("message", message)),
                            n -> { draft.clear(); messageOffset = 0; refreshMessages(); loadTickets(id(ticket)); });
                }), button("Read selected reply", () -> {
                    var m = selected(messages); if (m != null) detail(text(m, "sender_name"), text(m, "message"));
                }), button("Older replies", () -> { if (messages.getItems().size() == PAGE_SIZE) { messageOffset += PAGE_SIZE; refreshMessages(); } }),
                button("Newer replies", () -> { messageOffset = Math.max(0, messageOffset - PAGE_SIZE); refreshMessages(); }))));
        loadTickets(null); app.poll(this::refreshMessages);
    }
    void loadTickets(String select) {
        app.call(tickets, () -> app.api.get("/support?limit=" + PAGE_SIZE + "&offset=" + ticketOffset), n -> {
            var own = JSON.createArrayNode();
            n.forEach(t -> { if (text(t, "user_id").equals(app.userId())) own.add(t); });
            rows(tickets, own);
            if (select != null) tickets.getItems().stream().filter(t -> id(t).equals(select)).findFirst().ifPresent(tickets.getSelectionModel()::select);
        });
    }
    void refreshMessages() {
        var ticket = tickets.getSelectionModel().getSelectedItem();
        if (ticket == null) { messages.getItems().clear(); return; }
        if (messages.isDisabled()) return;
        String ticketId = id(ticket); int page = messageOffset;
        app.call(messages, () -> data("messages", app.api.get("/support/" + ticketId + "/messages?limit=" + PAGE_SIZE + "&offset=" + page),
                "ticket", app.api.get("/support/" + ticketId)), n -> {
            if (id(tickets.getSelectionModel().getSelectedItem()).equals(ticketId) && messageOffset == page) {
                ((com.fasterxml.jackson.databind.node.ObjectNode) tickets.getSelectionModel().getSelectedItem())
                        .setAll((com.fasterxml.jackson.databind.node.ObjectNode) n.path("ticket"));
                tickets.refresh(); rows(messages, n.path("messages"));
            }
        });
    }
}
