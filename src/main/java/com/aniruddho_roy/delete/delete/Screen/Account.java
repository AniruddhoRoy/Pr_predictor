package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.api.AdminApi;
import com.aniruddho_roy.delete.delete.api.AuthApi;
import com.aniruddho_roy.delete.delete.api.PlanApi;
import com.aniruddho_roy.delete.delete.api.SupportApi;
import com.aniruddho_roy.delete.delete.api.UserApi;
import com.aniruddho_roy.delete.delete.storage.TokenStorage;
import com.aniruddho_roy.delete.delete.ui.ActionButton;
import com.aniruddho_roy.delete.delete.ui.BaseScreen;
import com.aniruddho_roy.delete.delete.ui.Card;
import com.aniruddho_roy.delete.delete.ui.FormField;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import javafx.scene.layout.*;

import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;

public class Account extends BaseScreen {
    private final AuthApi auth = new AuthApi();
    private final FormField name = new FormField("Full name");
    private final FormField email = new FormField("Email");
    private final FormField currentPassword = new FormField("Current password", true);
    private final FormField newPassword = new FormField("New password", true);
    private final HBox forms = new HBox(16);
    private final GridPane summary = new GridPane();
    private final Label status = new Label();

    private final ActionButton admin = new ActionButton("Administration", this::openAdmin, false);

    public Account(Navigator navigator) {
        super(navigator);
        Label title = heading("Account", 28);
        title.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(title, Priority.ALWAYS);
        ActionButton signOut = new ActionButton("Sign out", () -> {
            TokenStorage.removeToken();
            navigator.loadAuthScreen();
        }, false);
        signOut.setId("account-sign-out");
        ActionButton refresh = new ActionButton("Refresh", this::load, false);
        refresh.setId("account-refresh");
        admin.managedProperty().bind(admin.visibleProperty());
        admin.setVisible(false);
        HBox header = new HBox(12, title, admin, refresh, signOut);
        header.setAlignment(Pos.CENTER_LEFT);

        name.setId("account-name");
        email.setId("account-email");
        currentPassword.setId("account-current-password");
        newPassword.setId("account-new-password");
        ActionButton save = new ActionButton("Save profile", this::saveProfile, true);
        save.setId("account-save");
        ActionButton change = new ActionButton("Change password", this::changePassword, false);
        change.setId("account-change-password");
        Card personal = new Card();
        personal.getChildren().addAll(heading("Profile", 17), name, email, save);
        Card password = new Card();
        password.getChildren().addAll(heading("Password", 17), currentPassword, newPassword, change);
        HBox.setHgrow(personal, Priority.ALWAYS);
        HBox.setHgrow(password, Priority.ALWAYS);
        forms.getChildren().addAll(personal, password);

        Card activity = new Card();
        summary.setId("account-summary");
        summary.setVgap(16);
        summary.setHgap(12);
        for (int i = 0; i < 4; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(25);
            summary.getColumnConstraints().add(column);
        }
        activity.getChildren().addAll(heading("Workspace activity", 17), summary);
        status.setId("account-status");
        status.setStyle("-fx-text-fill: " + COLORS.get("error") + ";");
        status.setWrapText(true);
        status.managedProperty().bind(status.visibleProperty());
        VBox page = new VBox(18, header, status, activity, forms);
        page.setPadding(new Insets(28));
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: " + COLORS.get("background") + ";");
        setCenter(scroll);
        forms.setDisable(true);
        load();
    }

    private void load() {
        admin.setVisible(false);
        try {
            JsonNode profile = auth.getProfile();
            admin.setVisible(profile.path("is_admin").asBoolean());
            JsonNode totals = new UserApi().mySummary();
            name.setText(profile.path("full_name").asText());
            email.setText(profile.path("email").asText());
            summary.getChildren().clear();
            metric(totals, "total_projects", "Projects");
            metric(totals, "credits", "AI credits");
            metric(totals, "owned_models", "My AI models");
            metric(totals, "saved_queries", "Saved queries");
            metric(totals, "query_runs", "Query runs");
            metric(totals, "successful_queries", "Successful queries");
            metric(totals, "pr_analyses", "PR analyses");
            forms.setDisable(false);
            status.setVisible(false);
        } catch (Exception error) {
            showError(error.getMessage());
        }
    }


    private void openAdmin() {
        try {
            JsonNode me = auth.getAdminProfile();
            if (!me.path("is_admin").asBoolean()) throw new Exception("Administrator access required.");
            ScrollPane page = new ScrollPane(new AdminScreen(navigator, me.required("id").asText()));
            page.setFitToWidth(true);
            setCenter(page);
        } catch (Exception ex) {
            admin.setVisible(false);
            showError(ex.getMessage());
        }
    }

    private void metric(JsonNode data, String key, String caption) {
        int index = summary.getChildren().size();
        Label label = new Label(caption);
        label.setStyle("-fx-text-fill: " + COLORS.get("muted") + ";");
        summary.add(new VBox(3, heading(data.path(key).asText("—"), 21), label), index % 4, index / 4);
    }

    private void saveProfile() {
        String fullName = name.getText().trim();
        String address = email.getText().trim();
        if (fullName.isEmpty() || address.isEmpty()) {
            showError("Enter your full name and email.");
            return;
        }
        try {
            auth.updateProfile(fullName, address);
            navigator.loadAccountScreen();
        } catch (Exception error) {
            showError(error.getMessage());
        }
    }

    private void changePassword() {
        String current = currentPassword.getText();
        String replacement = newPassword.getText();
        if (current.isEmpty() || replacement.length() < 8) {
            showError("Enter your current password and a new password of at least 8 characters.");
            return;
        }
        try {
            auth.changePassword(current, replacement);
            navigator.loadAccountScreen();
        } catch (Exception error) {
            showError(error.getMessage());
        }
    }

    private void showError(String reason) {
        status.setText(reason == null || reason.isBlank() ? "Request failed." : reason);
        status.setVisible(true);
    }

    private Label heading(String text, int size) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: " + size + "px; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("text") + ";");
        return label;
    }
}

/** Account opens this view only after the backend confirms administrator access. */
class AdminScreen extends VBox {
    private final Navigator nav;
    private final String myId;
    private final AdminApi api = new AdminApi();
    private final ComboBox<String> section = new ComboBox<>();
    private final Card content = new Card();
    private final Label error = new Label();
    private int offset;

    AdminScreen(Navigator nav, String myId) {
        super(12);
        this.nav = nav;
        this.myId = myId;
        setPadding(new Insets(28));
        Label title = new Label("Administration");
        title.setStyle("-fx-font-size: 26; -fx-font-weight: bold;");
        error.setStyle("-fx-text-fill: " + COLORS.get("error") + ";");
        error.setWrapText(true);
        error.managedProperty().bind(error.visibleProperty());
        section.getItems().addAll("Users", "Plans", "Redeem codes", "Prompts", "Shared models", "Support tickets");
        section.getSelectionModel().selectFirst();
        section.setOnAction(e -> { offset = 0; list(); });
        getChildren().addAll(title, new HBox(8, section, new ActionButton("Refresh", this::list, false),
                new ActionButton("Back to account", nav::loadAccountScreen, false)), error, content);
        list();
    }

    private void list() {
        error.setVisible(false);
        content.getChildren().clear();
        String type = section.getValue();
        try {
            if (type.equals("Shared models")) {
                content.getChildren().add(new ActionButton("Manage shared AI models", nav::loadAIModelsScreen, true));
                return;
            }
            JsonNode rows = switch (type) {
                case "Users" -> new UserApi().listUsers("", 51, offset);
                case "Plans" -> new PlanApi().listPlans();
                case "Redeem codes" -> api.listCodes();
                case "Prompts" -> api.listPrompts();
                default -> new SupportApi().listTickets(null, 51, offset);
            };
            boolean tickets = type.equals("Support tickets");
            boolean paged = tickets || type.equals("Users");
            if (!tickets) content.getChildren().add(new ActionButton("Create", () -> edit(null), true));
            for (int i = 0; i < (paged ? Math.min(50, rows.size()) : rows.size()); i++) {
                JsonNode row = rows.get(i);
                String id = row.required("id").asText();
                String label = switch (type) {
                    case "Users" -> row.path("full_name").asText() + " · " + row.path("email").asText()
                            + (row.path("is_admin").asBoolean() ? " · Admin" : "");
                    case "Redeem codes" -> row.path("code").asText() + " · " + row.path("redemption_count").asInt()
                            + "/" + row.path("max_redemptions").asInt() + " used";
                    case "Support tickets" -> row.path("subject").asText("Support ticket") + " · " + row.path("user_name").asText();
                    default -> row.path("name").asText();
                };
                Label name = new Label(label);
                name.setWrapText(true);
                name.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(name, Priority.ALWAYS);
                HBox line = new HBox(8, name);
                line.setAlignment(Pos.CENTER_LEFT);
                if (tickets) {
                    line.getChildren().add(new ActionButton("Read / reply", () -> nav.loadSupportScreen(id), false));
                    ComboBox<String> state = choice(row.path("status").asText(), "open", "in_progress", "resolved", "closed");
                    line.getChildren().addAll(state, new ActionButton("Update status",
                            () -> save(() -> api.updateTicketStatus(id, state.getValue())), false));
                } else {
                    line.getChildren().add(new ActionButton("Edit", () -> edit(row), false));
                    if (!type.equals("Prompts") && !(type.equals("Users") && myId.equals(id)))
                        line.getChildren().add(new ActionButton("Delete", () -> delete(type, id, label), false));
                }
                content.getChildren().add(line);
            }
            if (rows.isEmpty()) content.getChildren().add(new Label("No records on this page."));
            if (paged && (offset > 0 || rows.size() > 50)) {
                HBox pages = new HBox(8);
                if (offset > 0) pages.getChildren().add(new ActionButton("Previous", () -> { offset -= 50; list(); }, false));
                if (rows.size() > 50) pages.getChildren().add(new ActionButton("Next", () -> { offset += 50; list(); }, false));
                content.getChildren().add(pages);
            }
        } catch (Exception ex) { showError(ex.getMessage()); }
    }

    private interface Change { void run() throws Exception; }

    private void save(Change change) {
        try {
            change.run();
            list();
        } catch (NumberFormatException ex) {
            showError("Enter a valid number for the price, credits, or maximum uses.");
        } catch (Exception ex) { showError(ex.getMessage()); }
    }

    private void edit(JsonNode row) {
        content.getChildren().clear();
        error.setVisible(false);
        boolean creating = row == null;
        JsonNode data = creating ? com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode() : row;
        String id = data.path("id").asText();
        Change change;
        switch (section.getValue()) {
            case "Users" -> {
                TextField name = field("Full name", data.path("full_name").asText());
                TextField email = field("Email", data.path("email").asText());
                PasswordField password = new PasswordField();
                content.getChildren().addAll(new Label(creating ? "Password" : "New password (optional)"), password);
                CheckBox admin = check("Administrator", data.path("is_admin").asBoolean());
                admin.setDisable(myId.equals(id));
                change = () -> {
                    if (creating) api.createUser(name.getText(), email.getText(), password.getText(), admin.isSelected());
                    else {
                        Map<String, Object> values = new HashMap<>(Map.of("full_name", name.getText(),
                                "email", email.getText(), "is_admin", admin.isSelected()));
                        if (!password.getText().isEmpty()) values.put("password", password.getText());
                        api.updateUser(id, values);
                    }
                };
            }
            case "Plans", "Redeem codes" -> {
                boolean plan = section.getValue().equals("Plans");
                TextField name = field(plan ? "Plan name" : "Redeem code", data.path(plan ? "name" : "code").asText());
                TextField credits = field("Credits", data.path("added_limits").asText("100"));
                ComboBox<String> status = choice(data.path("status").asText("active"), "active", "inactive");
                content.getChildren().addAll(new Label("Status"), status);
                if (plan) {
                    TextField price = field("Price", data.path("cost").asText("0"));
                    TextField currency = field("Currency", data.path("currency").asText("USD"));
                    change = () -> {
                        long amount = Long.parseLong(credits.getText().trim());
                        BigDecimal cost = new BigDecimal(price.getText().trim());
                        if (creating) api.createPlan(name.getText(), amount, cost, currency.getText(), status.getValue());
                        else api.updatePlan(id, name.getText(), amount, cost, currency.getText(), status.getValue());
                    };
                } else {
                    TextField purpose = field("Purpose", data.path("purpose").asText(""));
                    TextField max = field("Maximum uses", data.path("max_redemptions").asText("1"));
                    change = () -> {
                        long amount = Long.parseLong(credits.getText().trim());
                        long uses = Long.parseLong(max.getText().trim());
                        if (creating) api.createCode(name.getText(), amount, purpose.getText(), status.getValue(), uses);
                        else api.updateCode(id, name.getText(), amount, purpose.getText(), status.getValue(), uses);
                    };
                }
            }
            case "Prompts" -> {
                TextField name = field("Name", data.path("name").asText());
                TextField description = field("Description", data.path("description").asText(""));
                ComboBox<String> type = choice(data.path("use_for").asText("SQL"), "SQL", "PR");
                TextArea prompt = new TextArea(data.path("prompt").asText());
                prompt.setWrapText(true);
                prompt.setPrefRowCount(5);
                content.getChildren().addAll(new Label("Type"), type, new Label("Prompt"), prompt);
                CheckBox active = check("Active", data.path("is_active").asBoolean(true));
                CheckBox use = check("In use", data.path("in_use").asBoolean());
                change = () -> {
                    if (creating) api.createPrompt(name.getText(), prompt.getText(), type.getValue(),
                            description.getText(), active.isSelected(), use.isSelected());
                    else api.updatePrompt(id, name.getText(), prompt.getText(), type.getValue(),
                            description.getText(), active.isSelected(), use.isSelected());
                };
            }
            default -> { return; }
        }
        content.getChildren().add(new HBox(8, new ActionButton("Save", () -> save(change), true),
                new ActionButton("Cancel", this::list, false)));
    }

    private void delete(String type, String id, String label) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete " + label + "?", ButtonType.OK, ButtonType.CANCEL);
        confirm.initOwner(getScene().getWindow());
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        save(() -> {
            switch (type) {
                case "Users" -> api.deleteUser(id);
                case "Plans" -> api.deletePlan(id);
                case "Redeem codes" -> api.deleteCode(id);
            }
        });
    }

    private TextField field(String label, String value) {
        TextField field = new TextField(value);
        content.getChildren().addAll(new Label(label), field);
        return field;
    }

    private CheckBox check(String label, boolean value) {
        CheckBox box = new CheckBox(label);
        box.setSelected(value);
        content.getChildren().add(box);
        return box;
    }

    private static ComboBox<String> choice(String current, String... options) {
        ComboBox<String> choices = new ComboBox<>();
        choices.getItems().addAll(options);
        choices.setValue(current);
        return choices;
    }

    private void showError(String message) {
        error.setText(message == null ? "Request failed." : message);
        error.setVisible(true);
    }
}
