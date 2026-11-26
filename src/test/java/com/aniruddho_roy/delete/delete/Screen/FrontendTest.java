package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.storage.TokenStorage;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.*;

import java.io.IOException;
import java.net.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.Function;
import java.util.prefs.Preferences;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

abstract class FrontendTest {
    static final ObjectMapper json = new ObjectMapper();
    static Stage stage;
    static Navigator navigator;
    private static HttpServer server;
    private static ProxySelector originalProxy;
    private static volatile Function<Request, JsonNode> routes;
    private static volatile Throwable fixtureFailure;

    record Request(String method, String path, String query, JsonNode body, String token) {}

    static class HttpError extends RuntimeException {
        final int status;

        HttpError(int status, String message) {
            super(message);
            this.status = status;
        }
    }

    @BeforeAll static void startFixture() throws Exception {
        // Fail before saving a fixture token if the test JVM isn't using isolated preferences.
        assertInstanceOf(TestPreferences.class, Preferences.userRoot());
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", FrontendTest::respond);
        server.start();
        originalProxy = ProxySelector.getDefault();
        var address = server.getAddress();
        // ApiRequest uses the Java HTTP client's default proxy when it is first initialized.
        ProxySelector.setDefault(new ProxySelector() {
            public List<Proxy> select(URI uri) { return List.of(new Proxy(Proxy.Type.HTTP, address)); }
            public void connectFailed(URI uri, SocketAddress socket, IOException cause) {}
        });
        var ready = new CountDownLatch(1);
        Platform.startup(() -> { Platform.setImplicitExit(false); ready.countDown(); });
        assertTrue(ready.await(15, TimeUnit.SECONDS), "JavaFX did not start");
    }

    @BeforeEach void openStage() throws Exception {
        fixtureFailure = null;
        routes = r -> { throw new AssertionError("Unexpected request: " + r.method() + " " + r.path()); };
        TokenStorage.saveToken("test-token");
        fx(() -> {
            stage = new Stage();
            Scene scene = new Scene(new VBox(), 1200, 800);
            navigator = new Navigator(stage, scene);
            stage.setScene(scene);
            stage.show();
            return null;
        });
    }

    @AfterEach void closeStage() throws Exception {
        fx(() -> { stage.close(); return null; });
        TokenStorage.removeToken();
        if (fixtureFailure != null) throw new AssertionError("Fixture request failed", fixtureFailure);
    }

    @AfterAll static void stopFixture() {
        if (server != null) {
            server.stop(0);
            ProxySelector.setDefault(originalProxy);
            Platform.exit();
        }
    }

    void serve(Function<Request, JsonNode> handler) {
        routes = handler;
    }

    private static void respond(HttpExchange exchange) throws IOException {
        try (exchange) {
            JsonNode response;
            int status = 200;
            try {
                URI uri = exchange.getRequestURI();
                String auth = exchange.getRequestHeaders().getFirst("Authorization");
                Request request = new Request(exchange.getRequestMethod(), uri.getPath(), uri.getQuery(),
                        json.readTree(exchange.getRequestBody()), auth == null ? null : auth.substring("Bearer ".length()));
                response = routes.apply(request);
            } catch (HttpError expected) {
                status = expected.status;
                response = obj("detail", expected.getMessage());
            } catch (Throwable failure) {
                fixtureFailure = failure;
                status = 500;
                response = obj("detail", "Unexpected fixture request");
            }
            byte[] body = json.writeValueAsBytes(response);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
        }
    }

    static ObjectNode obj(Object... pairs) {
        ObjectNode object = json.createObjectNode();
        for (int i = 0; i < pairs.length; i += 2) object.set((String) pairs[i], json.valueToTree(pairs[i + 1]));
        return object;
    }

    static <T> T fx(Callable<T> action) throws Exception {
        if (Platform.isFxApplicationThread()) return action.call();
        var task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(15, TimeUnit.SECONDS);
    }

    static void show(Runnable action) throws Exception {
        fx(() -> {
            action.run();
            Parent root = stage.getScene().getRoot();
            root.applyCss();
            root.layout();
            return null;
        });
    }

    static void await(Callable<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        do {
            if (fx(condition)) return;
            Thread.sleep(25);
        } while (System.nanoTime() < deadline);
        fail("Timed out waiting for the screen to update");
    }

    static Stream<Node> nodes(Node root) {
        if (root == null) return Stream.empty();
        Stream<Node> children = Stream.empty();
        if (root instanceof ScrollPane scroll) children = nodes(scroll.getContent());
        else if (root instanceof Parent parent)
            children = parent.getChildrenUnmodifiable().stream().flatMap(FrontendTest::nodes);
        return Stream.concat(Stream.of(root), children);
    }

    static Node node(String id) {
        return nodes(stage.getScene().getRoot()).filter(n -> id.equals(n.getId())).findFirst().orElse(null);
    }

    static Button button(Node root, String text) {
        return nodes(root).filter(n -> n instanceof Button b && text.equals(b.getText()))
                .map(Button.class::cast).findFirst().orElseThrow(() -> new AssertionError("Missing button: " + text));
    }
}
