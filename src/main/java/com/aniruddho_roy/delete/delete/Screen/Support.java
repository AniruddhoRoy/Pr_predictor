package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.api.SupportApi;
import com.aniruddho_roy.delete.delete.ui.*;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.Locale;

import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;
import static com.aniruddho_roy.delete.delete.additional.Constants.PAGE_SIZE;

public class Support extends BaseScreen {
    private final SupportApi api = new SupportApi();
    private final String ticketId;
    private final Card card = new Card();
    private final Label title = new Label("Support tickets");
    private final Label status = new Label();
    private final Label error = new Label();
    private final VBox rows = new VBox(12);
    private final ScrollPane scroll = new ScrollPane(rows);
    private final ComboBox<String> filter = new ComboBox<>();
    private final TextArea reply = new TextArea();
    private final ActionButton send = button("Send reply", "send", this::sendReply, true);
    private int offset;
    private final ActionButton newer = button("Newer", "newer", () -> load(offset - PAGE_SIZE), false);
    private final ActionButton older = button("Older", "older", () -> load(offset + PAGE_SIZE), false);

    public Support(Navigator navigator) {
        this(navigator, null);
    }

    public Support(Navigator navigator, String ticketId) {
        super(navigator);
        this.ticketId = ticketId;
        title.setId("support-title");
        title.setStyle("-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("text") + ";");
        error.setId("support-error");
        error.setWrapText(true);
        error.setStyle("-fx-text-fill: " + COLORS.get("error") + ";");
        error.managedProperty().bind(error.visibleProperty());
        error.setVisible(false);
        VBox page = new VBox(14, title, error, card);
        page.setPadding(new Insets(28));
        setCenter(page);

        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: " + COLORS.get("surface") + ";");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        VBox.setVgrow(card, Priority.ALWAYS);
        newer.setDisable(true);
        older.setDisable(true);
        ActionButton refresh = button("Refresh", "refresh", () -> load(offset), false);
        if (ticketId == null) {
            rows.setId("support-list");
            filter.setId("support-filter");
            filter.getItems().addAll("All statuses", "Open", "In progress", "Resolved", "Closed");
            filter.getSelectionModel().selectFirst();
            filter.setOnAction(event -> {
                offset = 0;
                rows.getChildren().clear();
                newer.setDisable(true);
                older.setDisable(true);
                load(0);
            });
            card.getChildren().add(new HBox(8, filter, refresh,
                    button("New ticket", "new", this::newTicket, true)));
        } else {
            rows.setId("support-messages");
            title.setText("Support ticket");
            status.setId("support-status");
            card.getChildren().addAll(new HBox(8,
                    button("All tickets", "back", navigator::loadSupportScreen, false), refresh), status);
        }
        card.getChildren().addAll(scroll, new HBox(8, newer, older));
        if (ticketId != null) {
            reply.setId("support-reply");
            reply.setPromptText("Write a reply");
            reply.setPrefRowCount(2);
            reply.setWrapText(true);
            reply.setDisable(true);
            send.setDisable(true);
            card.getChildren().addAll(reply, send);
        }
        load(0);
    }

    private void load(int pageOffset) {
        try {
            JsonNode data;
            if (ticketId == null) {
                String selected = filter.getValue();
                String value = selected.equals("All statuses") ? null : selected.toLowerCase(Locale.ROOT).replace(' ', '_');
                data = api.listTickets(value, PAGE_SIZE + 1, pageOffset);
                rows.getChildren().clear();
                for (int i = 0; i < Math.min(PAGE_SIZE, data.size()); i++) {
                    JsonNode ticket = data.get(i);
                    ActionButton open = new ActionButton("Open",
                            () -> navigator.loadSupportScreen(ticket.required("id").asText()), false);
                    rows.getChildren().add(new InfoRow("#", subject(ticket), statusText(ticket)
                            + " · " + ticket.path("updated_at").asText().replace('T', ' '), open));
                }
                if (data.isEmpty()) rows.getChildren().add(new Label("No tickets for this status."));
                scroll.setVvalue(0);
            } else {
                JsonNode ticket = api.getTicket(ticketId);
                title.setText(subject(ticket));
                status.setText("Status · " + statusText(ticket));
                boolean closed = ticket.path("status").asText().equals("closed");
                reply.setDisable(closed);
                send.setDisable(closed);
                reply.setPromptText(closed ? "This ticket is closed." : "Write a reply");
                data = api.listMessages(ticketId, PAGE_SIZE + 1, pageOffset);
                boolean atBottom = rows.getChildren().isEmpty() || offset != pageOffset || scroll.getVvalue() >= 0.98;
                rows.getChildren().clear();
                // Each page of messages arrives oldest first, including the extra row.
                for (int i = Math.max(0, data.size() - PAGE_SIZE); i < data.size(); i++) {
                    JsonNode message = data.get(i);
                    String sender = message.path("sender_name").asText();
                    if (message.path("is_from_admin").asBoolean()) sender += " (Support)";
                    Label author = new Label(sender + " · " + message.path("created_at").asText().replace('T', ' '));
                    author.setStyle("-fx-font-weight: bold; -fx-text-fill: " + COLORS.get("muted") + ";");
                    Label body = new Label(message.path("message").asText());
                    body.setWrapText(true);
                    rows.getChildren().add(new VBox(4, author, body));
                }
                if (data.isEmpty()) rows.getChildren().add(new Label("No messages yet."));
                if (atBottom) Platform.runLater(() -> scroll.setVvalue(1));
            }
            offset = pageOffset;
            newer.setDisable(offset == 0);
            older.setDisable(data.size() <= PAGE_SIZE);
            error.setVisible(false);
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void newTicket() {
        title.setText("New support ticket");
        error.setVisible(false);
        FormField subject = new FormField("Subject (optional)");
        subject.setId("support-subject");
        TextArea message = new TextArea();
        message.setId("support-message");
        message.setWrapText(true);
        message.setPromptText("Describe what you need help with");
        message.setPrefRowCount(5);
        ActionButton create = button("Create ticket", "create", () -> {
            String text = message.getText().strip();
            if (text.isEmpty()) {
                showError("Enter a message to open a ticket.");
                return;
            }
            try {
                JsonNode ticket = api.createTicket(subject.getText().strip(), text);
                navigator.loadSupportScreen(ticket.required("id").asText());
            } catch (Exception ex) {
                showError(ex.getMessage());
            }
        }, true);
        card.getChildren().setAll(subject, message, new HBox(8, create,
                button("Cancel", "cancel", navigator::loadSupportScreen, false)));
    }

    private void sendReply() {
        String text = reply.getText().strip();
        if (text.isEmpty()) {
            showError("Enter a reply first.");
            return;
        }
        try {
            api.sendMessage(ticketId, text);
            navigator.loadSupportScreen(ticketId);
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private static String subject(JsonNode ticket) {
        String subject = ticket.path("subject").asText("");
        return subject.isBlank() ? "Support ticket" : subject;
    }

    private static String statusText(JsonNode ticket) {
        String value = ticket.required("status").asText().replace('_', ' ');
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private static ActionButton button(String text, String id, Runnable action, boolean primary) {
        ActionButton button = new ActionButton(text, action, primary);
        button.setId("support-" + id);
        return button;
    }

    private void showError(String message) {
        error.setText(message == null || message.isBlank() ? "Could not load support." : message);
        error.setVisible(true);
    }
}
