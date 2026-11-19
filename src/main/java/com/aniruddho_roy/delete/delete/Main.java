package com.aniruddho_roy.delete.delete;

import com.aniruddho_roy.delete.delete.Backend.Api;
import com.aniruddho_roy.delete.delete.Screen.*;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.*;
import javafx.animation.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.geometry.*;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.util.concurrent.Callable;
import java.util.function.*;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.additional.Constants.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class Main extends Application {
    public final Api api;
    public JsonNode user;
    public final BorderPane root = new BorderPane();
    private final Label status = new Label();
    private final Label credits = new Label();
    private Timeline poll;
    private long generation;

    public Main() { this(new Api()); }
    public Main(Api api) { this.api = api; }

    @Override public void start(Stage stage) {
        Ui.owner = stage;
        var scene = new Scene(root);
        scene.getStylesheets().add(getClass().getResource(LIGHT_STYLESHEET).toExternalForm());
        stage.setTitle(APPLICATION_NAME);
        stage.setResizable(false);
        status.setWrapText(true);
        stage.setScene(scene);
        stage.setWidth(APPLICATION_WIDTH); stage.setHeight(APPLICATION_HEIGHT);
        login(); stage.show();
    }
    public String userId() { return id(user); }
    public void show(Supplier<Node> view) {
        if (poll != null) { poll.stop(); poll = null; }
        generation++; status.setText(""); root.setCenter(scroll(view.get()));
    }
    public void poll(Runnable refresh) {
        if (poll != null) poll.stop();
        poll = new Timeline(new KeyFrame(Duration.seconds(MESSAGE_POLL_SECONDS), e -> refresh.run()));
        poll.setCycleCount(Timeline.INDEFINITE); poll.play();
    }
    public void call(Node busy, Callable<JsonNode> work, Consumer<JsonNode> done) {
        long current = generation;
        Object request = new Object();
        if (busy != null) { busy.getProperties().put("request", request); busy.setDisable(true); }
        status.setText("Working…");
        Thread.startVirtualThread(() -> {
            try {
                JsonNode value = work.call();
                Platform.runLater(() -> {
                    if (!finish(busy, request, current)) return;
                    status.setText(""); done.accept(value);
                });
            } catch (Exception error) {
                Platform.runLater(() -> {
                    if (!finish(busy, request, current)) return;
                    if (error instanceof Api.ApiError e && e.status == 401 && api.token != null) login();
                    status.setText(error.getMessage() == null ? "Could not connect to the server." : error.getMessage());
                });
            }
        });
    }
    private boolean finish(Node busy, Object request, long current) {
        if (busy != null && busy.getProperties().get("request") != request) return false;
        if (busy != null) { busy.getProperties().remove("request"); busy.setDisable(false); }
        return current == generation;
    }
    public void refreshCredits() {
        call(credits, () -> api.get("/user/me/credits"), n -> credits.setText(n.path("usage_limit").asText() + " AI credits"));
    }
    public void login() {
        api.token = null; user = null; root.setLeft(null);
        root.setBottom(status); BorderPane.setMargin(status, new Insets(12, 24, 12, 24));
        show(() -> {
            var email = new TextField(); email.setPromptText("Email address");
            var password = new PasswordField(); password.setPromptText("Password");
            var form = page("Welcome to " + APPLICATION_NAME, "Your projects, tasks, and AI tools in one place.");
            form.setMaxWidth(LOGIN_FORM_WIDTH); form.getStyleClass().add("card");
            var signIn = primary("Sign in", () -> {
                var credentials = data("email", email.getText().strip(), "password", password.getText());
                call(form, () -> {
                    var result = api.post("/auth/login", credentials);
                    api.token = result.path("access_token").asText();
                    try { return api.get("/auth/me"); } catch (Exception e) { api.token = null; throw e; }
                }, n -> { user = n; home(); });
            });
            signIn.setDefaultButton(true);
            form.getChildren().addAll(new Label("Email"), email,
                    new Label("Password"), password, bar(signIn, button("Create account", this::register)));
            var wrap = new StackPane(form); wrap.setPadding(new Insets(40)); return wrap;
        });
    }
    private void register() {
        var f = new Form("Create your account");
        f.text("full_name", "Full name", "", true); f.text("email", "Email", "", true);
        f.password("password", "Password (at least 8 characters)", false);
        f.show().ifPresent(data -> call(root.getCenter(), () -> api.post("/auth/register", data),
                n -> info("Account created", "You can now sign in.")));
    }
    public void home() {
        var sidebar = new VBox(12, label(APPLICATION_NAME, "brand"), label(text(user, "full_name"), "muted"), credits);
        sidebar.setPadding(new Insets(24, 18, 24, 18)); sidebar.setPrefWidth(SIDEBAR_WIDTH); sidebar.getStyleClass().add("sidebar");
        sidebar.getChildren().add(button("Projects", () -> show(() -> new ProjectsPage(this))));
        sidebar.getChildren().add(button("Private tasks", () -> show(() -> new TasksPage(this, null))));
        sidebar.getChildren().add(button("AI models", () -> show(() -> new ModelsPage(this))));
        sidebar.getChildren().add(button("Credits & plans", () -> show(() -> new CreditsPage(this))));
        sidebar.getChildren().add(button("People", () -> show(() -> new DirectoryPage(this))));
        sidebar.getChildren().add(button("Messages", () -> show(() -> new MessagesPage(this, null))));
        sidebar.getChildren().add(button("Support", () -> show(() -> new SupportPage(this))));
        sidebar.getChildren().add(button("Account", () -> show(() -> new AccountPage(this))));
        sidebar.getChildren().add(button("Sign out", this::login));
        root.setLeft(sidebar); show(() -> new AccountPage(this)); refreshCredits();
    }
    public void chooseModel(Consumer<JsonNode> use) {
        call(null, () -> api.get("/llms"), models -> {
            var active = JSON.createArrayNode();
            models.forEach(m -> { if (m.path("is_active").asBoolean()) active.add(m); });
            if (active.isEmpty()) { info("No active models", "Add a model or ask support to configure a shared model."); return; }
            var f = new Form("Choose an AI model");
            f.choice("llm_id", "Model", active, "model", "", false);
            f.show().ifPresent(d -> active.forEach(m -> { if (id(m).equals(text(d, "llm_id"))) use.accept(m); }));
        });
    }
    @Override public void stop() { if (poll != null) poll.stop(); api.token = null; }
    public static void main(String[] args) { launch(args); }
}
