package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.aniruddho_roy.delete.delete.Backend.Api;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.stage.*;
import org.junit.jupiter.api.*;
import java.util.ArrayList;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static org.junit.jupiter.api.Assertions.*;

/** Exercises the real connection dialog with an in-memory API; never uses a server. */
class DatabaseFormTest {
    static Stage stage;
    Main app;
    QueriesPage page;
    FakeApi api;

    static <T> T fx(Callable<T> action) throws Exception {
        var task = new FutureTask<T>(action);
        Platform.runLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }
    static void waitFor(Callable<Boolean> condition) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < end) {
            if (fx(condition)) return;
            Thread.sleep(30);
        }
        fail("The connection form did not reach the expected state");
    }
    static DialogPane dialog() {
        return Window.getWindows().stream().filter(Window::isShowing)
                .map(w -> w.getScene().getRoot()).filter(DialogPane.class::isInstance)
                .map(DialogPane.class::cast).findFirst().orElse(null);
    }
    static TextField field(String name) { return (TextField) dialog().lookup("#" + name); }
    static Button save() { return (Button) dialog().lookupButton(ButtonType.OK); }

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
            app = new Main(api);
            app.start(stage);
            app.user = data("id", "owner", "full_name", "Test Owner");
            app.show(() -> page = new QueriesPage(app, data("id", "project", "owner_id", "owner")));
            return null;
        });
        waitFor(() -> page.connections.getValue() != null && !page.isDisabled());
    }
    void open(boolean edit) throws Exception {
        fx(() -> { Platform.runLater(() -> page.connectionForm(edit ? api.connection : null)); return null; });
        waitFor(() -> dialog() != null);
        fx(() -> {
            field("name").setText("Local test database");
            field("host").setText("mysql_test");
            field("database_name").setText("sample_db");
            field("user_name").setText("sample_user");
            return null;
        });
    }
    void submitPort(String port) throws Exception {
        fx(() -> {
            var input = field("port");
            assertTrue(input.isEditable());
            input.requestFocus(); input.selectAll(); input.replaceSelection(port);
            assertFalse(save().isDisabled());
            save().fire(); // Submit while the typed port field still has focus.
            return null;
        });
        waitFor(() -> dialog() == null && !page.isDisabled() && !page.connections.isDisabled());
    }
    @Test void creatingConnectionSendsCustomCredentialsAndTypedPort() throws Exception {
        open(false);
        fx(() -> {
            field("host").setText("db.example.com");
            field("database_name").setText("reports");
            field("user_name").setText("report_user");
            field("password").setText("test-only-password");
            return null;
        });
        assertEquals("3306", fx(() -> field("port").getText()));
        submitPort("26458");
        assertEquals(1, api.writes.get());
        assertEquals("POST", api.method);
        assertEquals("/queries/connections", api.path);
        assertEquals(26458, api.body.path("port").asInt());
        assertTrue(api.body.path("port").isIntegralNumber());
        assertEquals("project", api.body.path("project_id").asText());
        assertEquals("db.example.com", api.body.path("host").asText());
        assertEquals("reports", api.body.path("database_name").asText());
        assertEquals("report_user", api.body.path("user_name").asText());
        assertEquals("test-only-password", api.body.path("password").asText());
        assertEquals("mysql", api.body.path("database_type").asText());
    }
    @Test void editingConnectionSendsDirectlyTypedPort() throws Exception {
        open(true);
        fx(() -> {
            field("host").setText("warehouse.example.com");
            field("database_name").setText("analytics");
            field("user_name").setText("analyst");
            return null;
        });
        assertEquals("3306", fx(() -> field("port").getText()));
        submitPort("3309");
        assertEquals("PUT", api.method);
        assertEquals("/queries/connections/connection", api.path);
        assertEquals(3309, api.body.path("port").asInt());
        assertEquals("warehouse.example.com", api.body.path("host").asText());
        assertEquals("analytics", api.body.path("database_name").asText());
        assertEquals("analyst", api.body.path("user_name").asText());
        assertTrue(api.body.path("password").isNull(), "A blank edit password must keep the stored password");
    }
    @Test void invalidPortsCannotBeSaved() throws Exception {
        open(false);
        for (String port : new String[]{"", "0", "65536", "-1", "abc", "3306.5", "99999999999999999"}) {
            fx(() -> {
                field("port").setText(port);
                assertTrue(save().isDisabled(), "Invalid port: " + port);
                save().fire();
                assertNotNull(dialog());
                return null;
            });
            assertEquals(0, api.writes.get());
        }
        fx(() -> { field("port").setText("3306"); assertFalse(save().isDisabled()); return null; });
    }
    @Test void lowestAndHighestValidPortsAreSaved() throws Exception {
        open(false); submitPort("1");
        assertEquals(1, api.body.path("port").asInt());
        open(true); submitPort("65535");
        assertEquals(65535, api.body.path("port").asInt());
        assertEquals(2, api.writes.get());
    }
    @AfterEach void closeDialogs() throws Exception {
        fx(() -> {
            for (var window : new ArrayList<>(Window.getWindows())) {
                if (window.getScene().getRoot() instanceof DialogPane pane)
                    ((Button) pane.lookupButton(pane.getButtonTypes().contains(ButtonType.CANCEL) ? ButtonType.CANCEL : ButtonType.OK)).fire();
            }
            app.stop(); stage.hide();
            return null;
        });
    }
    @AfterAll static void closeStage() throws Exception {
        fx(() -> { stage.close(); Ui.owner = null; return null; });
    }

    static class FakeApi extends Api {
        volatile JsonNode connection = data("id", "connection", "name", "Existing database", "host", "test-mysql",
                "port", 3306, "database_name", "sample_db", "user_name", "sample_user", "created_by", "owner");
        volatile JsonNode body;
        volatile String method, path;
        final AtomicInteger writes = new AtomicInteger();
        FakeApi() { super("http://unused.invalid"); }
        @Override public JsonNode request(String method, String path, JsonNode body) {
            if (method.equals("GET")) {
                if (path.startsWith("/queries/connections?")) return JSON.createArrayNode().add(connection);
                if (path.contains("/saved") || path.contains("/runs")) return JSON.createArrayNode();
                throw new AssertionError("Unexpected request: " + path);
            }
            if (!(method.equals("POST") || method.equals("PUT")) || !path.startsWith("/queries/connections"))
                throw new AssertionError("Unexpected write: " + method + " " + path);
            this.method = method; this.path = path; this.body = body.deepCopy();
            var saved = (com.fasterxml.jackson.databind.node.ObjectNode) body.deepCopy();
            saved.put("id", "connection"); saved.put("created_by", "owner");
            connection = saved;
            writes.incrementAndGet();
            return saved;
        }
    }
}
