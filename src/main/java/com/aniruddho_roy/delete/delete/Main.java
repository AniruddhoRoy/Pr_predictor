package com.aniruddho_roy.delete.delete;

import com.aniruddho_roy.delete.delete.Backend.Api;
import com.aniruddho_roy.delete.delete.Screen.*;
import com.aniruddho_roy.delete.delete.additional.Theme;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.*;
import javafx.animation.*;
import javafx.beans.property.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.geometry.*;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.function.*;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.additional.Constants.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class Main extends Application {
    public final Api api;
    public JsonNode user;
    public final BorderPane root = new BorderPane();
    public final LongProperty creditBalance = new SimpleLongProperty(-1);
    private final Label status = new Label();
    private final ArrayList<Button> navigation = new ArrayList<>();
    private Label credits = new Label(), creditHint = new Label();
    private Timeline poll;
    private long generation;
    private Object statusRequest;
    private boolean creditWarningOpen;

    public Main() { this(new Api()); }
    public Main(Api api) { this.api = api; }

    @Override public void start(Stage stage) {
        Ui.owner = stage;
        var scene = new Scene(root);
        scene.getStylesheets().add(Theme.STYLESHEET);
        stage.setTitle(APPLICATION_NAME); stage.setResizable(false);
        status.setWrapText(true); status.setMaxWidth(Double.MAX_VALUE);
        status.getStyleClass().add("status-bar");
        status.visibleProperty().bind(status.textProperty().isNotEmpty());
        status.managedProperty().bind(status.visibleProperty());
        root.setBottom(status);
        stage.setScene(scene);
        stage.setWidth(APPLICATION_WIDTH); stage.setHeight(APPLICATION_HEIGHT);
        login(); stage.show();
    }
    public String userId() { return id(user); }
    public void show(Supplier<Node> view) {
        stopPolling(); generation++; status.setText(""); statusRequest = null;
        root.setCenter(scroll(view.get()));
    }
    public void navigate(String name, Supplier<Node> view) {
        navigation.forEach(button -> {
            button.getStyleClass().remove("active");
            if (button.getText().equals(name)) button.getStyleClass().add("active");
        });
        show(view);
    }
    public void poll(Runnable refresh) {
        stopPolling();
        poll = new Timeline(new KeyFrame(Duration.seconds(MESSAGE_POLL_SECONDS), e -> refresh.run()));
        poll.setCycleCount(Timeline.INDEFINITE); poll.play();
    }
    public void stopPolling() { if (poll != null) { poll.stop(); poll = null; } }
    public void call(Node busy, Callable<JsonNode> work, Consumer<JsonNode> done) {
        call(busy, work, done, false);
    }
    public void call(Node busy, Callable<JsonNode> work, Consumer<JsonNode> done, boolean quiet) {
        long current = generation;
        Object request = new Object();
        if (busy != null) { busy.getProperties().put("request", request); busy.setDisable(true); }
        if (!quiet) {
            statusRequest = request; status.getStyleClass().remove("error"); status.setText("Working…");
        }
        Thread.startVirtualThread(() -> {
            try {
                JsonNode value = work.call();
                Platform.runLater(() -> {
                    if (!finish(busy, request, current)) return;
                    if (statusRequest == request) status.setText("");
                    done.accept(value);
                });
            } catch (Exception error) {
                Platform.runLater(() -> {
                    if (!finish(busy, request, current)) return;
                    if (error instanceof Api.ApiError e && e.status == 401 && api.token != null) login();
                    statusRequest = null;
                    if (!status.getStyleClass().contains("error")) status.getStyleClass().add("error");
                    status.setText(error.getMessage() == null ? "Could not connect to the server." : error.getMessage());
                    if (error instanceof Api.ApiError e && e.status == 402) insufficientCredits(error.getMessage());
                });
            }
        });
    }
    private boolean finish(Node busy, Object request, long current) {
        if (busy != null && busy.getProperties().get("request") != request) return false;
        if (busy != null) { busy.getProperties().remove("request"); busy.setDisable(false); }
        return current == generation;
    }
    public void setCredits(long value) {
        creditBalance.set(value); credits.setText(value + " AI credits");
        credits.getStyleClass().remove("warning-text");
        if (value < SHARED_MODEL_CREDIT_COST) credits.getStyleClass().add("warning-text");
        creditHint.setText(value < SHARED_MODEL_CREDIT_COST ? "Low balance for system AI" : SHARED_MODEL_CREDIT_COST + " credits per system request");
    }
    public void refreshCredits() {
        call(credits, () -> api.get("/user/me/credits"), n -> setCredits(n.path("usage_limit").asLong()), true);
    }
    private void insufficientCredits(String message) {
        if (creditWarningOpen) return;
        creditWarningOpen = true;
        try {
            warning("Insufficient AI credits", message + "\n\nSystem models need " + SHARED_MODEL_CREDIT_COST
                    + " credits for each PR analysis or SQL generation. Add credits in Credits & plans, or choose your own model.");
        } finally { creditWarningOpen = false; }
    }
    public void login() {
        api.token = null; user = null; root.setLeft(null); creditBalance.set(-1);
        show(() -> {
            var email = new TextField(); email.setPromptText("you@example.com");
            var password = new PasswordField(); password.setPromptText("Your password");
            var form = page("Welcome to " + APPLICATION_NAME, "One place for your projects, conversations, and AI tools.");
            form.setMaxWidth(LOGIN_FORM_WIDTH); form.setMaxHeight(Region.USE_PREF_SIZE); form.getStyleClass().add("card");
            var signIn = primary("Sign in", () -> {
                var credentials = data("email", email.getText().strip(), "password", password.getText());
                call(form, () -> {
                    var result = api.post("/auth/login", credentials);
                    api.token = result.path("access_token").asText();
                    try { return api.get("/auth/me"); } catch (Exception e) { api.token = null; throw e; }
                }, n -> { user = n; home(); });
            });
            signIn.setDefaultButton(true);
            form.getChildren().addAll(new Label("Email"), email, new Label("Password"), password,
                    bar(signIn, button("Create account", this::register)));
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
    private Button nav(String name, Supplier<Node> view) {
        var button = button(name, () -> navigate(name, view));
        button.getStyleClass().add("nav-button"); navigation.add(button); return button;
    }
    public void home() {
        navigation.clear(); credits = label("Loading credits…", "heading"); creditHint = label("", "caption");
        var brand = new HBox(10, avatar("P"), new VBox(2, label(APPLICATION_NAME, "brand"), label("Your project workspace", "caption")));
        brand.setAlignment(Pos.CENTER_LEFT);
        var sidebar = new VBox(6, brand, new Separator(), label("WORKSPACE", "eyebrow"),
                nav("Account", () -> new AccountPage(this)),
                nav("Projects", () -> new ProjectsPage(this)),
                nav("Private tasks", () -> new TasksPage(this, null)),
                nav("Messages", () -> new MessagesPage(this, null)),
                label("TOOLS & SUPPORT", "eyebrow"),
                nav("AI models", () -> new ModelsPage(this)),
                nav("Credits & plans", () -> new CreditsPage(this)),
                nav("People", () -> new DirectoryPage(this)),
                nav("Support", () -> new SupportPage(this)));
        var space = new Region(); VBox.setVgrow(space, Priority.ALWAYS);
        var topUp = button("Add credits →", () -> navigate("Credits & plans", () -> new CreditsPage(this)));
        topUp.getStyleClass().add("link");
        var balance = new VBox(5, credits, creditHint, topUp); balance.getStyleClass().add("credit-card");
        var identity = new HBox(9, avatar(text(user, "full_name")), new VBox(2, label("SIGNED IN AS", "eyebrow"), label(text(user, "full_name"), "chat-name")));
        identity.setAlignment(Pos.CENTER_LEFT);
        var signOut = button("Sign out", this::login); signOut.getStyleClass().add("sign-out");
        sidebar.getChildren().addAll(space, balance, identity, signOut);
        sidebar.setPadding(new Insets(20, 15, 14, 15)); sidebar.setPrefWidth(SIDEBAR_WIDTH);
        sidebar.setMinWidth(SIDEBAR_WIDTH); sidebar.getStyleClass().add("sidebar");
        root.setLeft(sidebar); navigate("Account", () -> new AccountPage(this)); refreshCredits();
    }
    public void chooseModel(Consumer<JsonNode> use) {
        call(null, () -> data("models", api.get("/llms"), "balance", api.get("/user/me/credits")), result -> {
            var active = JSON.createArrayNode();
            result.path("models").forEach(m -> { if (m.path("is_active").asBoolean()) active.add(m); });
            long balance = result.path("balance").path("usage_limit").asLong(); setCredits(balance);
            if (active.isEmpty()) { info("No active models", "Add your own model or ask support about system models."); return; }
            var f = new Form("Choose an AI model");
            f.note("Available balance: " + balance + " credits. System models use " + SHARED_MODEL_CREDIT_COST + "; your personal models use 0 app credits.");
            f.choice("llm_id", "Model", active, "model", "", false);
            f.show().ifPresent(d -> active.forEach(model -> {
                if (!id(model).equals(text(d, "llm_id"))) return;
                if (model.path("is_shared").asBoolean() && balance < SHARED_MODEL_CREDIT_COST) {
                    insufficientCredits("Your available balance is " + balance + " credits."); return;
                }
                use.accept(model);
            }));
        });
    }
    @Override public void stop() { stopPolling(); api.token = null; }
    public static void main(String[] args) { launch(args); }
}
