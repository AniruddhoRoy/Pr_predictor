package com.aniruddho_roy.delete.delete.Screen.Adminscreen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.api.SupportApi;
import com.aniruddho_roy.delete.delete.ui.ActionButton;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.control.ComboBox;

class SupportTickets extends AdminSection {
    private final Navigator navigator;

    SupportTickets(Navigator navigator) {
        super("Support Tickets");
        this.navigator = navigator;
    }

    void list() throws Exception {
        JsonNode tickets = new SupportApi().listTickets(null, 51, offset);
        for (int i = 0; i < Math.min(50, tickets.size()); i++) {
            JsonNode ticket = tickets.get(i);
            String id = ticket.required("id").asText();
            ComboBox<String> state = choice(ticket.path("status").asText(), "open", "in_progress", "resolved", "closed");
            row(ticket.path("subject").asText("Support ticket") + " · " + ticket.path("user_name").asText(),
                    new ActionButton("Read / reply", () -> navigator.loadSupportScreen(id), false), state,
                    new ActionButton("Update status", () -> save(() -> api.updateTicketStatus(id, state.getValue())), false));
        }
        pages(tickets.size());
    }
}
