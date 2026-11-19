package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.aniruddho_roy.delete.delete.Backend.Api;
import com.aniruddho_roy.delete.delete.additional.Theme;
import java.util.concurrent.atomic.AtomicBoolean;
import javafx.scene.paint.Color;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.*;
import org.junit.jupiter.api.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import static org.junit.jupiter.api.Assertions.*;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.additional.Constants.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ClientIntegrationTest {
    static Main app;
    static Stage stage;
    static Api owner, member, admin;
    static JsonNode project;
    static Throwable fxError;

    static String env(String name) { return System.getenv("WORKSPACE_TEST_" + name); }
    static <T> T fx(Callable<T> action) throws Exception {
        var future = new FutureTask<T>(action); Platform.runLater(future); return future.get(15, TimeUnit.SECONDS);
    }
    static void waitFor(Callable<Boolean> condition) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        while (System.nanoTime() < end) {
            if (fxError != null) throw new AssertionError("JavaFX error", fxError);
            if (fx(condition)) return;
            Thread.sleep(80);
        }
        fail("UI did not reach the expected state");
    }
    static List<Node> nodes(Node root) {
        var result = new ArrayList<Node>(); result.add(root);
        if (root instanceof Parent parent) for (var child : parent.getChildrenUnmodifiable()) result.addAll(nodes(child));
        if (root instanceof ScrollPane scroll && scroll.getContent() != null && !result.contains(scroll.getContent())) result.addAll(nodes(scroll.getContent()));
        return result;
    }
    static Button button(Node root, String label) {
        return nodes(root).stream().filter(n -> n instanceof Button b && b.getText().equals(label))
                .map(n -> (Button)n).findFirst().orElseThrow(() -> new AssertionError("Missing button: " + label));
    }
    static boolean hasButton(Node root, String label) {
        return nodes(root).stream().anyMatch(n -> n instanceof Button b && b.getText().equals(label));
    }
    static void click(Node root, String text) throws Exception {
        fx(() -> { Platform.runLater(() -> button(root, text).fire()); return null; });
    }
    static DialogPane dialog() {
        for (var window : Window.getWindows()) {
            if (window.isShowing() && window.getScene() != null && window.getScene().getRoot() instanceof DialogPane pane) return pane;
        }
        return null;
    }
    static void submit(Map<String,String> fields) throws Exception {
        waitFor(() -> dialog() != null);
        fx(() -> {
            var pane = dialog();
            fields.forEach((key, value) -> {
                var input = pane.lookup("#" + key);
                if (input instanceof TextInputControl text) text.setText(value);
                else if (input instanceof ComboBox<?> combo) {
                    @SuppressWarnings("unchecked") var strings = (ComboBox<String>) combo; strings.setValue(value);
                } else throw new AssertionError("Missing form input: " + key);
            });
            ((Button) pane.lookupButton(ButtonType.OK)).fire(); return null;
        });
    }
    @BeforeAll static void start() throws Exception {
        Assumptions.assumeTrue(env("URL") != null, "Set WORKSPACE_TEST_* variables for isolated integration checks.");
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> fxError = error);
        var ready = new CountDownLatch(1);
        Platform.startup(() -> { Platform.setImplicitExit(false); ready.countDown(); });
        assertTrue(ready.await(15, TimeUnit.SECONDS));
        owner = client("OWNER"); member = client("MEMBER"); admin = client("ADMIN");
        project = owner.get("/projects/" + env("PROJECT"));
        fx(() -> {
            app = new Main(new Api(env("URL"))); stage = new Stage(); app.start(stage); stage.setTitle(APPLICATION_NAME + " · UI verification");
            app.api.token = env("OWNER_TOKEN"); app.user = owner.get("/auth/me"); app.home();
            return null;
        });
    }
    static Api client(String actor) {
        var client = new Api(env("URL")); client.token = env(actor + "_TOKEN"); return client;
    }
    @Test @Order(0) void fixedWindowAndInternalSettings() throws Exception {
        assertFalse(fx(() -> stage.isResizable()));
        assertEquals(APPLICATION_WIDTH, fx(() -> stage.getWidth()), 1.0);
        assertEquals(APPLICATION_HEIGHT, fx(() -> stage.getHeight()), 1.0);
        var profile = owner.get("/auth/me");
        fx(() -> { app.login(); return null; });
        assertFalse(fx(() -> nodes(app.root).stream().anyMatch(n -> n instanceof Label label && label.getText().equals("API server"))));
        assertEquals(2L, fx(() -> nodes(app.root.getCenter()).stream().filter(n -> n instanceof TextField && n.isVisible() && n.isManaged()).count()));
        fx(() -> { app.api.token = env("OWNER_TOKEN"); app.user = profile; app.home(); return null; });
    }
    @Test @Order(0) void offlineServerHasAnActionableError() throws Exception {
        int port;
        try (var socket = new java.net.ServerSocket(0)) { port = socket.getLocalPort(); }
        var offline = new Api("http://127.0.0.1:" + port);
        var error = assertThrows(Api.ApiError.class, () -> offline.get("/health"));
        assertEquals(0, error.status);
        assertTrue(error.getMessage().contains("Start the backend"));
    }
    @Test @Order(1) void privateTaskFormsAndProjectPermissions() throws Exception {
        var page = fx(() -> { app.show(() -> new TasksPage(app, null)); return (TasksPage)((ScrollPane)app.root.getCenter()).getContent(); });
        waitFor(() -> !page.tasks.isDisabled());
        click(page, "New task");
        submit(Map.of("title", "UI private task", "description", "Created using the actual form"));
        waitFor(() -> page.tasks.getItems().stream().anyMatch(t -> text(t, "title").equals("UI private task")));
        var task = fx(() -> page.tasks.getItems().stream().filter(t -> text(t, "title").equals("UI private task")).findFirst().orElseThrow());
        assertEquals(404, assertThrows(Api.ApiError.class, () -> member.get("/task/" + id(task))).status);
        fx(() -> { page.tasks.getSelectionModel().select(task); return null; });
        click(page, "Edit task"); submit(Map.of("title", "UI private task", "status", "done"));
        waitFor(() -> page.tasks.getItems().stream().anyMatch(t -> id(t).equals(id(task)) && text(t,"status").equals("done")));
        assertFalse(text(owner.get("/task/" + id(task)), "completed_at").isEmpty());
        fx(() -> { page.tasks.getItems().stream().filter(t -> id(t).equals(id(task))).findFirst().ifPresent(page.tasks.getSelectionModel()::select); return null; });
        click(page, "Delete task"); submit(Map.of());
        waitFor(() -> page.tasks.getItems().stream().noneMatch(t -> id(t).equals(id(task))));
        var managerView = fx(() -> { app.show(() -> new TasksPage(app, project)); return (TasksPage)((ScrollPane)app.root.getCenter()).getContent(); });
        assertTrue(fx(() -> hasButton(managerView, "New task")));
        var memberProfile = member.get("/auth/me");
        var employeeView = fx(() -> {
            app.api.token = env("MEMBER_TOKEN"); app.user = memberProfile;
            app.show(() -> new TasksPage(app, project));
            return (TasksPage)((ScrollPane)app.root.getCenter()).getContent();
        });
        waitFor(() -> !employeeView.tasks.isDisabled() && !employeeView.tasks.getItems().isEmpty());
        assertFalse(fx(() -> hasButton(employeeView, "New task")));
        assertFalse(fx(() -> hasButton(employeeView, "Edit task")));
        assertEquals(403, assertThrows(Api.ApiError.class, () -> member.post("/task", data("title","Denied","project_id",id(project)))).status);
        var ownerProfile = owner.get("/auth/me");
        fx(() -> { app.api.token = env("OWNER_TOKEN"); app.user = ownerProfile; return null; });
    }
    @Test @Order(2) void modelsCreditsAndQueryResults() throws Exception {
        long before = owner.get("/user/me/credits").path("usage_limit").asLong();
        var beforeSummary = owner.get("/user/me/summary");
        owner.post("/queries/connections/" + env("CONNECTION") + "/generate",
                data("message","List sample items", "llm_id", env("SHARED_MODEL")));
        assertEquals(before - 3, owner.get("/user/me/credits").path("usage_limit").asLong());
        owner.post("/queries/connections/" + env("CONNECTION") + "/generate",
                data("message","List sample items", "llm_id", env("PRIVATE_MODEL")));
        assertEquals(before - 3, owner.get("/user/me/credits").path("usage_limit").asLong());
        var page = fx(() -> {
            app.show(() -> new QueriesPage(app, project));
            return (QueriesPage)((ScrollPane)app.root.getCenter()).getContent();
        });
        waitFor(() -> page.connections.getValue() != null && !page.saved.getItems().isEmpty());
        var generated = owner.post("/queries/connections/" + env("CONNECTION") + "/generate",
                data("message","List the sample items", "llm_id",env("PRIVATE_MODEL")));
        assertTrue(text(generated,"sql_code").contains("demo_items"));
        fx(() -> { page.sql.setText(text(generated,"sql_code")); return null; });
        click(page, "Execute SQL"); submit(Map.of());
        waitFor(() -> dialog() != null && dialog().lookupButton(ButtonType.CLOSE) != null);
        assertTrue(fx(() -> nodes(dialog()).stream().anyMatch(n -> n instanceof TableView<?> t && t.getColumns().size() == 2 && t.getItems().size() == 2)));
        fx(() -> { ((Button)dialog().lookupButton(ButtonType.CLOSE)).fire(); return null; });
        waitFor(() -> page.runs.getItems().stream().anyMatch(n -> text(n,"status").equals("succeeded")));
        var savedRun = member.post("/queries/saved/" + env("SAVED_QUERY") + "/execute", null);
        assertEquals("succeeded", text(savedRun,"status"));
        assertEquals(2, savedRun.path("result_json").path("row_count").asInt());
        assertTrue(owner.get("/queries/connections/" + env("CONNECTION") + "/runs").size() >= 2);
        var analysis = owner.post("/projects/" + env("PROJECT") + "/repositories/" + env("REPOSITORY") + "/pull-requests/1/analyze",
                data("llm_id",env("PRIVATE_MODEL")));
        assertTrue(text(analysis,"analysis").contains("Review"));
        var afterSummary = owner.get("/user/me/summary");
        assertEquals(beforeSummary.path("pr_analyses").asLong() + 1, afterSummary.path("pr_analyses").asLong());
        assertEquals(beforeSummary.path("query_runs").asLong() + 1, afterSummary.path("query_runs").asLong());
        assertEquals(beforeSummary.path("successful_queries").asLong() + 1, afterSummary.path("successful_queries").asLong());
        assertEquals(402, assertThrows(Api.ApiError.class, () -> member.post("/queries/connections/" + env("CONNECTION") + "/generate",
                data("message","List items", "llm_id",env("SHARED_MODEL")))).status);
        assertEquals(402, assertThrows(Api.ApiError.class, () -> member.post("/projects/" + env("PROJECT") + "/repositories/" + env("REPOSITORY") + "/pull-requests/1/analyze",
                data("llm_id",env("SHARED_MODEL")))).status);
        assertEquals(0, member.get("/user/me/summary").path("pr_analyses").asInt());
        var unavailable = admin.post("/llms", data("model","unavailable-system-model","server_url","http://127.0.0.1:1","api_key",""));
        try {
            long balance = owner.get("/user/me/credits").path("usage_limit").asLong();
            assertEquals(502, assertThrows(Api.ApiError.class, () -> owner.post("/projects/" + env("PROJECT") + "/repositories/" + env("REPOSITORY") + "/pull-requests/1/analyze",
                    data("llm_id",id(unavailable)))).status);
            assertEquals(balance, owner.get("/user/me/credits").path("usage_limit").asLong());
            assertEquals(afterSummary.path("pr_analyses").asLong(), owner.get("/user/me/summary").path("pr_analyses").asLong());
        } finally { admin.delete("/llms/" + id(unavailable)); }
    }
    @Test @Order(2) void pullRequestsLoadOnePageAtATime() throws Exception {
        var requests = new CopyOnWriteArrayList<String>();
        var api = new Api("http://unused.invalid") {
            @Override public JsonNode get(String path) {
                requests.add(path);
                var result = JSON.createArrayNode();
                boolean first = path.endsWith("?page=1&limit=" + PAGE_SIZE);
                boolean second = path.endsWith("?page=2&limit=" + PAGE_SIZE);
                if (!first && !second) throw new AssertionError("Unexpected page request: " + path);
                for (int i = 0; i < (first ? PAGE_SIZE : 1); i++)
                    result.add(data("number", first ? 100 - i : 1, "name", "PR " + i, "status", "open"));
                return result;
            }
        };
        var page = fx(() -> {
            var preview = new Main(api);
            app.show(() -> new PullRequestsPage(preview, project, data("id", "paged-repo", "name", "Paged repository")));
            return (PullRequestsPage)((ScrollPane)app.root.getCenter()).getContent();
        });
        waitFor(() -> !page.pulls.isDisabled() && page.pulls.getItems().size() == PAGE_SIZE);
        assertEquals(1, requests.size());
        assertTrue(fx(() -> page.newer.isDisabled()));
        assertFalse(fx(() -> page.older.isDisabled()));
        click(page, "Older");
        waitFor(() -> !page.pulls.isDisabled() && page.pageNumber == 2);
        assertEquals(1, fx(() -> page.pulls.getItems().getFirst().path("number").asInt()));
        assertTrue(fx(() -> page.older.isDisabled()));
        click(page, "Newer");
        waitFor(() -> !page.pulls.isDisabled() && page.pageNumber == 1);
        assertEquals(PAGE_SIZE, fx(() -> page.pulls.getItems().size()));
        assertEquals(3, requests.size());
        click(page, "Refresh");
        waitFor(() -> !page.pulls.isDisabled() && requests.size() == 4);
        assertTrue(fx(() -> page.newer.isDisabled()));
    }
    @Test @Order(2) void modelsArePrivateAndAccountShowsRealTotals() throws Exception {
        var shared = owner.get("/llms/" + env("SHARED_MODEL"));
        assertTrue(shared.path("is_shared").asBoolean());
        for (String field : List.of("server_url", "owner_id", "api_key", "created_at", "updated_at")) assertFalse(shared.has(field), field);
        var personal = owner.get("/llms/" + env("PRIVATE_MODEL"));
        assertEquals(env("OWNER_ID"), text(personal, "owner_id"));
        assertFalse(text(personal, "server_url").isEmpty());
        assertFalse(personal.has("api_key"));
        assertEquals(404, assertThrows(Api.ApiError.class, () -> owner.post("/llms/" + env("PRIVATE_MODEL") + "/use",
                data("message","Generic chat is unavailable"))).status);
        var models = fx(() -> {
            app.show(() -> new ModelsPage(app));
            return (ModelsPage)((ScrollPane)app.root.getCenter()).getContent();
        });
        waitFor(() -> !models.models.isDisabled() && !models.systemModels.getItems().isEmpty());
        assertFalse(fx(() -> hasButton(models, "Use selected model")));
        assertEquals(3, fx(() -> models.systemModels.getColumns().size()));
        assertTrue(fx(() -> models.models.getItems().stream().allMatch(m -> text(m,"owner_id").equals(env("OWNER_ID")))));
        assertTrue(fx(() -> models.systemModels.getItems().stream().noneMatch(m -> m.has("server_url") || m.has("owner_id"))));
        var account = fx(() -> {
            app.show(() -> new AccountPage(app));
            return (AccountPage)((ScrollPane)app.root.getCenter()).getContent();
        });
        waitFor(() -> account.summary != null);
        var summary = owner.get("/user/me/summary");
        assertEquals(summary.path("total_projects").asText(), fx(() -> account.projects.getText()));
        assertEquals(summary.path("query_runs").asText(), fx(() -> account.queries.getText()));
        assertEquals(summary.path("owned_models").asText(), fx(() -> account.models.getText()));
        assertEquals(summary.path("credits").asLong(), fx(() -> app.creditBalance.get()));
        assertEquals(1, summary.path("total_projects").asInt());
    }
    @Test @Order(2) void insufficientCreditWarningsRemainVisible() throws Exception {
        var usePersonal = new AtomicBoolean();
        var used = new AtomicBoolean();
        var api = new Api("http://unused.invalid") {
            @Override public JsonNode get(String path) {
                if (path.equals("/user/me/credits")) return data("usage_limit", 0);
                if (path.equals("/llms")) return JSON.createArrayNode().add(data("id","chosen", "model",
                        usePersonal.get() ? "Your model" : "System model", "is_active",true, "is_shared",!usePersonal.get()));
                throw new AssertionError("Unexpected request " + path);
            }
        };
        var preview = fx(() -> new Main(api));
        fx(() -> { preview.chooseModel(model -> used.set(true)); return null; });
        waitFor(() -> dialog() != null && dialog().lookup("#llm_id") != null);
        submit(Map.of());
        waitFor(() -> dialog() != null && nodes(dialog()).stream().anyMatch(n -> n instanceof Label l && l.getText().contains("Insufficient AI credits")));
        assertFalse(used.get());
        fx(() -> { preview.call(null, () -> data(), ignored -> {}, true); return null; });
        assertNotNull(fx(ClientIntegrationTest::dialog));
        fx(() -> { ((Button)dialog().lookupButton(ButtonType.OK)).fire(); return null; });
        usePersonal.set(true);
        fx(() -> { preview.chooseModel(model -> used.set(true)); return null; });
        waitFor(() -> dialog() != null && dialog().lookup("#llm_id") != null);
        submit(Map.of());
        waitFor(used::get);
        fx(() -> {
            preview.call(null, () -> { throw new Api.ApiError(402, "At least 3 AI credits are required"); }, ignored -> {});
            return null;
        });
        waitFor(() -> dialog() != null && nodes(dialog()).stream().anyMatch(n -> n instanceof Label l && l.getText().contains("Insufficient AI credits")));
        fx(() -> { ((Button)dialog().lookupButton(ButtonType.OK)).fire(); return null; });
    }
    @Test @Order(3) void messageAndSupportPolling() throws Exception {
        var recipient = owner.get("/user/" + env("MEMBER_ID"));
        var page = fx(() -> {
            app.show(() -> new MessagesPage(app, recipient));
            return (MessagesPage)((ScrollPane)app.root.getCenter()).getContent();
        });
        waitFor(() -> page.path() != null && !page.messages.isDisabled());
        fx(() -> { page.draft.setText("Message from JavaFX"); return null; });
        click(page, "Send");
        waitFor(() -> page.messages.getItems().stream().anyMatch(n -> text(n,"body").equals("Message from JavaFX")));
        member.post("/conversation/users/" + env("OWNER_ID") + "/messages", data("body","Reply found by polling"));
        waitFor(() -> page.messages.getItems().stream().anyMatch(n -> text(n,"body").equals("Reply found by polling")));
        waitFor(() -> !page.messages.lookupAll(".message-bubble").isEmpty());
        assertTrue(fx(() -> page.draft.localToScene(page.draft.getBoundsInLocal()).getMaxY() <= stage.getScene().getHeight()), "Direct-message composer must be visible");
        assertTrue(fx(() -> page.chats.getItems().stream().noneMatch(c -> id(c).equals(id(project)))));
        fx(() -> { page.draft.setText("Keep my draft while messages refresh"); return null; });
        member.post("/conversation/users/" + env("OWNER_ID") + "/messages", data("body","A second direct reply"));
        waitFor(() -> page.messages.getItems().stream().anyMatch(n -> text(n,"body").equals("A second direct reply")));
        assertEquals("Keep my draft while messages refresh", fx(() -> page.draft.getText()));
        member.post("/conversation/projects/" + id(project) + "/messages", data("body","Project-only update"));
        var projectPage = fx(() -> {
            app.show(() -> new ProjectPage(app, project));
            return (ProjectPage)((ScrollPane)app.root.getCenter()).getContent();
        });
        var tabs = fx(() -> nodes(projectPage).stream().filter(n -> n instanceof TabPane).map(n -> (TabPane)n).findFirst().orElseThrow());
        fx(() -> { tabs.getSelectionModel().select(tabs.getTabs().stream().filter(t -> t.getText().equals("Messages")).findFirst().orElseThrow()); return null; });
        var group = fx(() -> (ProjectMessagesPage)tabs.getSelectionModel().getSelectedItem().getContent());
        waitFor(() -> group.thread.messages.getItems().stream().anyMatch(n -> text(n,"body").equals("Project-only update")));
        fx(() -> { group.thread.draft.setText("Project reply from JavaFX"); return null; });
        click(group, "Send");
        waitFor(() -> group.thread.messages.getItems().stream().anyMatch(n -> text(n,"body").equals("Project reply from JavaFX")));
        assertTrue(group.thread.path.contains("/projects/" + id(project)));
        assertTrue(fx(() -> group.thread.draft.localToScene(group.thread.draft.getBoundsInLocal()).getMaxY() <= stage.getScene().getHeight()), "Project-message composer must be visible");
        var direct = fx(() -> {
            app.show(() -> new MessagesPage(app, recipient));
            return (MessagesPage)((ScrollPane)app.root.getCenter()).getContent();
        });
        waitFor(() -> direct.path() != null && !direct.messages.getItems().isEmpty());
        assertTrue(fx(() -> direct.messages.getItems().stream().noneMatch(n -> text(n,"body").contains("Project-only"))));
        assertTrue(fx(() -> direct.chats.getItems().stream().noneMatch(n -> id(n).equals(id(project)))));
        var ticket = owner.post("/support", data("subject","UI verification ticket","message","Please help"));
        var support = fx(() -> {
            app.show(() -> new SupportPage(app));
            return (SupportPage)((ScrollPane)app.root.getCenter()).getContent();
        });
        waitFor(() -> support.tickets.getItems().stream().anyMatch(n -> id(n).equals(id(ticket))));
        fx(() -> { support.tickets.getItems().stream().filter(n -> id(n).equals(id(ticket))).findFirst().ifPresent(support.tickets.getSelectionModel()::select); return null; });
        waitFor(() -> !support.messages.getItems().isEmpty());
        admin.post("/support/" + id(ticket) + "/messages", data("message","Support reply found by polling"));
        waitFor(() -> support.messages.getItems().stream().anyMatch(n -> text(n,"message").equals("Support reply found by polling")));
        assertFalse(fx(() -> hasButton(support, "Change status")));
        admin.put("/support/" + id(ticket), data("status","closed"));
        waitFor(() -> text(support.tickets.getSelectionModel().getSelectedItem(),"status").equals("closed"));
        admin.put("/support/" + id(ticket), data("status","open"));
        waitFor(() -> text(support.tickets.getSelectionModel().getSelectedItem(),"status").equals("open"));
    }
    @Test @Order(4) void navigationIsClientOnlyAndLight() throws Exception {
        fx(() -> { app.home(); return null; });
        assertTrue(fx(() -> hasButton(app.root, "Projects") && hasButton(app.root,"People")));
        assertFalse(fx(() -> hasButton(app.root,"Manage users") || hasButton(app.root,"Prompts") || hasButton(app.root,"Theme")));
        assertEquals(1, fx(() -> stage.getScene().getStylesheets().size()));
        assertEquals(Theme.STYLESHEET, fx(() -> stage.getScene().getStylesheets().getFirst()));
        assertEquals(Color.web(COLORS.get("background")), fx(() -> app.root.getBackground().getFills().getFirst().getFill()));
        assertEquals(403, assertThrows(Api.ApiError.class, () -> owner.get("/admin/me")).status);
        assertTrue(admin.get("/admin/me").path("is_admin").asBoolean());
    }
    @AfterAll static void stop() throws Exception {
        if (app == null) return;
        if ("1".equals(env("PREVIEW")) && fxError == null) {
            fx(() -> { app.home(); return null; });
            System.out.println("GUI_READY: PR Workspace UI verification");
            int seconds = env("PREVIEW_SECONDS") == null ? 60 : Integer.parseInt(env("PREVIEW_SECONDS"));
            long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds);
            while (System.nanoTime() < until && fx(stage::isShowing)) Thread.sleep(500);
        }
        fx(() -> { app.stop(); stage.close(); return null; }); Platform.exit();
    }
}
