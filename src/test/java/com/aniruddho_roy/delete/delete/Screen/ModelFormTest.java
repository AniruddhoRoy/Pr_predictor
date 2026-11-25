package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.aniruddho_roy.delete.delete.Backend.Api;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.*;
import org.junit.jupiter.api.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static org.junit.jupiter.api.Assertions.*;

/** Real forms and model selection, backed entirely by local in-memory responses. */
class ModelFormTest {
    static Stage stage;
    Main app;
    ModelsPage page;
    FakeApi api;
    static <T> T fx(Callable<T> action) throws Exception {
        var task = new FutureTask<T>(action); Platform.runLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }
    static void waitFor(Callable<Boolean> condition) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < end) {
            if (fx(condition)) return;
            Thread.sleep(30);
        }
        fail("The model form did not reach the expected state");
    }
    static DialogPane dialog() {
        return Window.getWindows().stream().filter(Window::isShowing)
                .map(w -> w.getScene().getRoot()).filter(DialogPane.class::isInstance)
                .map(DialogPane.class::cast).findFirst().orElse(null);
    }
    static TextField field(String name) { return (TextField) dialog().lookup("#" + name); }
    static Button save() { return (Button) dialog().lookupButton(ButtonType.OK); }
    static List<Node> nodes(Node root) {
        var all = new ArrayList<Node>(); all.add(root);
        if (root instanceof Parent parent) parent.getChildrenUnmodifiable().forEach(child -> all.addAll(nodes(child)));
        return all;
    }
    @BeforeAll static void startToolkit() throws Exception {
        var ready = new CountDownLatch(1);
        try { Platform.startup(ready::countDown); }
        catch (IllegalStateException alreadyStarted) { ready.countDown(); }
        assertTrue(ready.await(10, TimeUnit.SECONDS));
        fx(() -> { Platform.setImplicitExit(false); stage = new Stage(); return null; });
    }
    @BeforeEach void showPage() throws Exception {
        api = new FakeApi();
        fx(() -> {
            app = new Main(api); app.start(stage);
            app.user = data("id", "owner", "full_name", "Test Owner");
            app.show(() -> page = new ModelsPage(app));
            return null;
        });
        waitFor(() -> !page.models.isDisabled() && page.models.getItems().size() == 1);
    }
    void open(boolean edit) throws Exception {
        fx(() -> { Platform.runLater(() -> page.edit(edit ? api.own : null)); return null; });
        waitFor(() -> dialog() != null);
    }
    @Test void creatingModelSendsFriendlyNameAndProviderModelSeparately() throws Exception {
        open(false);
        fx(() -> {
            field("name").setText("My Gemini model");
            field("model").setText("gemini-3.5-flash-lite");
            field("server_url").setText("https://provider.invalid/v1");
            field("api_key").setText("test-only-key");
            save().fire(); return null;
        });
        waitFor(() -> api.body != null && dialog() == null && !page.models.isDisabled());
        assertEquals("POST", api.method);
        assertEquals("/llms", api.path);
        assertEquals("My Gemini model", api.body.path("name").asText());
        assertEquals("gemini-3.5-flash-lite", api.body.path("model").asText());
        assertEquals("test-only-key", api.body.path("api_key").asText());
    }
    @Test void renamingModelKeepsProviderNameAndStoredApiKey() throws Exception {
        open(true);
        fx(() -> {
            assertEquals("My Gemini model", field("name").getText());
            assertEquals("gemini-3.5-flash-lite", field("model").getText());
            field("name").setText("My SQL assistant");
            save().fire(); return null;
        });
        waitFor(() -> api.body != null && dialog() == null && !page.models.isDisabled());
        assertEquals("PUT", api.method);
        assertEquals("/llms/own-model", api.path);
        assertEquals("My SQL assistant", api.body.path("name").asText());
        assertEquals("gemini-3.5-flash-lite", api.body.path("model").asText());
        assertTrue(api.body.path("api_key").isNull());
    }
    @Test void modelTablesShowOwnDetailsAndOnlySharedDisplayName() throws Exception {
        fx(() -> {
            assertEquals(5, page.models.getColumns().size());
            assertEquals("My Gemini model", page.models.getColumns().get(0).getCellData(0));
            assertEquals("gemini-3.5-flash-lite", page.models.getColumns().get(1).getCellData(0));
            assertEquals(3, page.systemModels.getColumns().size());
            assertEquals("Team assistant", page.systemModels.getColumns().get(0).getCellData(0));
            var shared = page.systemModels.getItems().getFirst();
            assertFalse(shared.has("model")); assertFalse(shared.has("server_url")); assertFalse(shared.has("api_key"));
            var legacy = data("id", "legacy", "model", "legacy-provider-model", "is_shared", false);
            assertEquals("legacy-provider-model · 0 credits", Ui.choices(JSON.createArrayNode().add(legacy), "model", false)
                    .getConverter().toString(legacy));
            return null;
        });
    }
    void selectModel(String wanted, String display) throws Exception {
        waitFor(() -> dialog() != null && dialog().lookup("#llm_id") != null);
        fx(() -> {
            @SuppressWarnings("unchecked") var choices = (ComboBox<JsonNode>) dialog().lookup("#llm_id");
            var selected = choices.getItems().stream().filter(n -> id(n).equals(wanted)).findFirst().orElseThrow();
            assertEquals(display, choices.getConverter().toString(selected));
            choices.setValue(selected); save().fire(); return null;
        });
    }
    @Test void sqlGenerationUsesSelectedModelIdDespiteFriendlyLabel() throws Exception {
        var queries = fx(() -> {
            app.show(() -> new QueriesPage(app, data("id", "project", "owner_id", "owner")));
            return (QueriesPage) ((ScrollPane) app.root.getCenter()).getContent();
        });
        waitFor(() -> queries.connections.getValue() != null);
        fx(() -> { Platform.runLater(queries::generate); return null; });
        waitFor(() -> dialog() != null && dialog().lookup("#message") != null);
        fx(() -> { ((TextArea) dialog().lookup("#message")).setText("List sample items"); save().fire(); return null; });
        selectModel("own-model", "My Gemini model · 0 credits");
        waitFor(() -> queries.sql.getText().equals("SELECT * FROM items"));
        assertEquals("/queries/connections/connection/generate", api.path);
        assertEquals("own-model", api.body.path("llm_id").asText());
        assertEquals("List sample items", api.body.path("message").asText());
    }
    @Test void prAnalysisUsesSharedModelIdDespiteFriendlyLabel() throws Exception {
        var pulls = fx(() -> {
            app.show(() -> new PullRequestsPage(app, data("id", "project"), data("id", "repo", "name", "Backend")));
            return (PullRequestsPage) ((ScrollPane) app.root.getCenter()).getContent();
        });
        waitFor(() -> !pulls.pulls.getItems().isEmpty());
        fx(() -> {
            pulls.pulls.getSelectionModel().selectFirst();
            ((Button) nodes(pulls).stream().filter(n -> n instanceof Button b && b.getText().equals("Analyze selected PR"))
                    .findFirst().orElseThrow()).fire();
            return null;
        });
        selectModel("shared-model", "Team assistant · 3 credits");
        waitFor(() -> api.body != null && api.path.endsWith("/analyze") && dialog() != null);
        assertEquals("/projects/project/repositories/repo/pull-requests/7/analyze", api.path);
        assertEquals("shared-model", api.body.path("llm_id").asText());
        fx(() -> {
            assertTrue(nodes(dialog()).stream().anyMatch(n -> n instanceof TextArea text && text.getText().contains("Sample PR analysis")));
            return null;
        });
    }
    @AfterEach void closeDialogs() throws Exception {
        fx(() -> {
            for (var window : new ArrayList<>(Window.getWindows())) {
                if (window.getScene().getRoot() instanceof DialogPane pane) {
                    var buttons = pane.getButtonTypes();
                    var type = buttons.contains(ButtonType.CANCEL) ? ButtonType.CANCEL : buttons.getFirst();
                    ((Button) pane.lookupButton(type)).fire();
                }
            }
            app.stop(); stage.hide(); return null;
        });
    }
    @AfterAll static void closeStage() throws Exception {
        fx(() -> { stage.close(); Ui.owner = null; return null; });
    }
    static class FakeApi extends Api {
        volatile JsonNode own = data("id", "own-model", "name", "My Gemini model", "model", "gemini-3.5-flash-lite",
                "server_url", "https://provider.invalid/v1", "owner_id", "owner", "is_active", true, "is_shared", false);
        final JsonNode shared = data("id", "shared-model", "name", "Team assistant", "model", "private-provider-name",
                "server_url", "https://private.invalid/v1", "api_key", "hidden-test-key", "owner_id", "admin", "is_active", true, "is_shared", true);
        volatile String method, path;
        volatile JsonNode body;
        FakeApi() { super("http://unused.invalid"); }
        @Override public JsonNode request(String method, String path, JsonNode body) {
            if (method.equals("GET")) {
                if (path.equals("/llms")) return JSON.createArrayNode().add(own).add(shared);
                if (path.equals("/user/me/credits")) return data("usage_limit", 20);
                if (path.startsWith("/queries/connections?")) return JSON.createArrayNode().add(data("id", "connection", "name", "Test database"));
                if (path.contains("/saved") || path.contains("/runs")) return JSON.createArrayNode();
                if (path.contains("/pull-requests?")) return JSON.createArrayNode().add(data("id", "pull", "number", 7, "name", "Test pull request", "status", "open"));
                throw new AssertionError("Unexpected read: " + path);
            }
            this.method = method; this.path = path; this.body = body.deepCopy();
            if (path.equals("/llms") || path.equals("/llms/own-model")) {
                var saved = (com.fasterxml.jackson.databind.node.ObjectNode) body.deepCopy();
                saved.put("id", "own-model"); saved.put("owner_id", "owner"); own = saved;
                return saved;
            }
            if (path.endsWith("/generate")) return data("sql_code", "SELECT * FROM items");
            if (path.endsWith("/analyze")) return data("analysis", "Sample PR analysis", "warnings", JSON.createArrayNode());
            throw new AssertionError("Unexpected write: " + path);
        }
    }
}