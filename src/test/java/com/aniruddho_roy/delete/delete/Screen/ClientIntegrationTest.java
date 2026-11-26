package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.aniruddho_roy.delete.delete.storage.TokenStorage;
import com.aniruddho_roy.delete.delete.ui.FormField;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.Node;
import javafx.scene.control.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static com.aniruddho_roy.delete.delete.additional.Constants.*;
import static org.junit.jupiter.api.Assertions.*;

class ClientIntegrationTest extends FrontendTest {
    private static boolean label(Node root, String text) {
        return nodes(root).anyMatch(n -> n instanceof Label l && text.equals(l.getText()));
    }

    private static void click(String id) throws Exception {
        show(() -> ((Button) node(id)).fire());
    }

    @Test void signedOutWindowUsesFixedDimensionsAndInternalServerAddress() throws Exception {
        TokenStorage.removeToken();
        show(() -> new Main().start(stage));
        fx(() -> {
            assertInstanceOf(Auth.class, stage.getScene().getRoot());
            assertFalse(stage.isResizable());
            assertEquals(APPLICATION_WIDTH, stage.getWidth(), 1);
            assertEquals(APPLICATION_HEIGHT, stage.getHeight(), 1);
            assertFalse(label(stage.getScene().getRoot(), "API server"));
            return null;
        });
    }

    @Test void accountDisplaysBackendTotalsAndClientNavigation() throws Exception {
        serve(r -> switch (r.path()) {
            case "/auth/me" -> obj("id", "owner", "full_name", "Test User", "email", "user@example.test");
            case "/user/me/summary" -> obj("total_projects", 2, "credits", 17, "owned_models", 3, "saved_queries", 4,
                    "query_runs", 12, "successful_queries", 11, "pr_analyses", 5);
            default -> throw new AssertionError(r.path());
        });
        show(navigator::loadAccountScreen);
        fx(() -> {
            assertEquals("Test User", ((FormField) node("account-name")).getText());
            for (String v : List.of("2", "17", "3", "4", "12", "11", "5"))
                assertTrue(label(node("account-summary"), v), v);
            var root = stage.getScene().getRoot();
            assertNotNull(button(root, "People"));
            assertNotNull(button(root, "Projects"));
            assertTrue(nodes(root).noneMatch(n -> n instanceof Button b
                    && List.of("Theme", "Prompts", "Manage users").contains(b.getText())));
            assertTrue(stage.getScene().getStylesheets().stream().anyMatch(s -> s.endsWith("/css/dropdowns.css")));
            return null;
        });
    }

    @Test void privateTasksStaySeparateAndOnlyManagerCanChangeProjectTasks() throws Exception {
        var manager = new AtomicBoolean(true);
        var personal = json.createArrayNode();
        serve(r -> switch (r.path()) {
            case "/projects/project" -> obj("id", "project", "owner_id", "owner");
            case "/auth/me" -> obj("id", manager.get() ? "owner" : "member");
            case "/projects/project/members", "/projects/project/repositories" -> json.createArrayNode();
            case "/task" -> {
                if (r.method().equals("POST")) {
                    assertFalse(r.body().hasNonNull("project_id"));
                    personal.add(obj("id", "private", "title", r.body().required("title").asText()));
                    yield personal.get(0);
                }
                if (r.query().contains("project_id=project"))
                    yield json.createArrayNode().add(obj("id", "project-task", "title", "Shared task", "project_id", "project"));
                yield personal;
            }
            default -> throw new AssertionError(r.path());
        });
        show(navigator::loadPrivateTasksScreen);
        click("private-task-add");
        show(() -> ((FormField) node("private-task-title")).setText("Personal task"));
        click("private-task-save");
        assertTrue(fx(() -> label(node("private-task-list"), "Personal task")));
        show(() -> navigator.loadProjectTasksScreen("project", "Project"));
        assertTrue(fx(() -> node("project-task-add").isVisible()));
        assertNotNull(fx(() -> button(node("project-task-list"), "Edit")));
        manager.set(false);
        click("project-task-refresh");
        fx(() -> {
            assertTrue(label(node("project-task-list"), "Shared task"));
            assertFalse(label(node("project-task-list"), "Personal task"));
            assertFalse(node("project-task-add").isVisible());
            assertTrue(nodes(node("project-task-list")).noneMatch(n -> n instanceof Button));
            return null;
        });
    }

    @Test void pullRequestsLoadOnePageAtATime() throws Exception {
        var pages = new CopyOnWriteArrayList<String>();
        serve(r -> switch (r.path()) {
            case "/projects/p" -> obj("owner_id", "manager");
            case "/auth/me" -> obj("id", "member");
            case "/projects/p/repositories" -> json.createArrayNode().add(obj("id", "repo", "name", "Backend"));
            case "/projects/p/repositories/repo/pull-requests" -> {
                pages.add(r.query());
                var items = json.createArrayNode();
                int count = r.query().startsWith("page=1&") ? PAGE_SIZE : 1;
                for (int i = 0; i < count; i++) items.add(obj("number", i + 1, "name", "Fix " + i, "status", "open"));
                yield items;
            }
            default -> throw new AssertionError(r.path());
        });
        show(() -> navigator.loadProjectRepositoriesScreen("p", "Project"));
        show(() -> button(node("repos-list"), "Open PRs").fire());
        assertTrue(fx(() -> node("pulls-newer").isDisabled()));
        assertFalse(fx(() -> node("pulls-older").isDisabled()));
        click("pulls-older");
        assertTrue(fx(() -> node("pulls-older").isDisabled()));
        click("pulls-newer");
        assertEquals(List.of("page=1&limit=" + PAGE_SIZE, "page=2&limit=" + PAGE_SIZE, "page=1&limit=" + PAGE_SIZE), pages);
    }

    @Test void insufficientCreditsAreVisibleAndUserCanRetry() throws Exception {
        var balance = new AtomicInteger(0);
        var analyses = new AtomicInteger();
        serve(r -> switch (r.path()) {
            case "/llms" -> json.createArrayNode().add(obj("id", "system", "name", "System", "is_active", true, "is_shared", true));
            case "/user/me/credits" -> obj("usage_limit", balance.get());
            case "/projects/p/repositories/r/pull-requests/1/analyze" -> {
                analyses.incrementAndGet();
                throw new HttpError(402, "Not enough credits");
            }
            default -> throw new AssertionError(r.path());
        });
        show(() -> navigator.loadPullRequestAnalysisScreen("p", "r", "Backend", 1, "Fix"));
        await(() -> stage.getScene().lookup("#pr-analysis-run") != null);
        click("pr-analysis-run");
        await(() -> label(stage.getScene().getRoot(), "This analysis requires 3 AI credits."));
        assertEquals(0, analyses.get());
        balance.set(3);
        click("pr-analysis-run");
        await(() -> label(stage.getScene().getRoot(), "Not enough AI credits."));
        assertEquals(1, analyses.get());
    }

    @Test void sqlExecutionDisplaysTheReturnedRows() throws Exception {
        var statement = new AtomicReference<String>();
        serve(r -> switch (r.path()) {
            case "/llms" -> json.createArrayNode();
            case "/queries/connections/db/execute" -> {
                statement.set(r.body().required("sql_code").asText());
                var result = obj("row_count", 2);
                result.putArray("columns").add("id").add("name");
                var rows = result.putArray("rows");
                rows.addArray().add(1).add("First");
                rows.addArray().add(2).add("Second");
                yield obj("status", "succeeded").set("result_json", result);
            }
            default -> throw new AssertionError(r.path());
        });
        show(() -> navigator.loadSQLWorkspaceScreen("p", "Project", "db", "Database"));
        show(() -> ((TextArea) node("sql-editor")).setText("SELECT id, name FROM items"));
        click("sql-execute");
        assertEquals("SELECT id, name FROM items", statement.get());
        fx(() -> {
            var table = (TableView<?>) nodes(node("sql-result")).filter(TableView.class::isInstance).findFirst().orElseThrow();
            assertEquals(2, table.getColumns().size());
            assertEquals(2, table.getItems().size());
            assertEquals("Second", table.getColumns().get(1).getCellData(1));
            return null;
        });
    }

    @Test void directAndProjectThreadsUseSeparateEndpointsAndRefreshKeepsDraft() throws Exception {
        var direct = json.createArrayNode();
        var group = json.createArrayNode();
        serve(r -> {
            if (r.path().equals("/auth/me")) return obj("id", "owner");
            var thread = switch (r.path()) {
                case "/conversation/users/member/messages" -> direct;
                case "/conversation/projects/p/messages" -> group;
                default -> throw new AssertionError(r.path());
            };
            if (r.method().equals("POST")) {
                var sent = obj("sender_id", "owner", "body", r.body().required("body").asText());
                thread.add(sent);
                return sent;
            }
            return thread;
        });
        show(() -> navigator.loadMessagesScreen("member", "Member"));
        show(() -> ((TextArea) node("messages-draft")).setText("Direct message"));
        click("messages-send");
        assertTrue(fx(() -> label(node("messages-list"), "Direct message")));
        direct.add(obj("sender_id", "member", "body", "Member reply"));
        show(() -> ((TextArea) node("messages-draft")).setText("Unsent draft"));
        click("messages-refresh");
        assertTrue(fx(() -> label(node("messages-list"), "Member reply")));
        assertEquals("Unsent draft", fx(() -> ((TextArea) node("messages-draft")).getText()));
        show(() -> navigator.loadProjectMessagesScreen("p", "Project"));
        show(() -> ((TextArea) node("messages-draft")).setText("Project update"));
        click("messages-send");
        assertTrue(fx(() -> label(node("messages-list"), "Project update")));
        assertFalse(fx(() -> label(node("messages-list"), "Direct message")));
    }

    @Test void supportRefreshShowsRepliesAndClosedTicketState() throws Exception {
        var closed = new AtomicBoolean();
        var messages = json.createArrayNode();
        serve(r -> switch (r.path()) {
            case "/support/ticket" -> obj("id", "ticket", "subject", "Test ticket", "status", closed.get() ? "closed" : "open");
            case "/support/ticket/messages" -> messages;
            default -> throw new AssertionError(r.path());
        });
        show(() -> navigator.loadSupportScreen("ticket"));
        assertFalse(fx(() -> node("support-send").isDisabled()));
        messages.add(obj("sender_name", "Agent", "message", "Support reply", "is_from_admin", true));
        closed.set(true);
        click("support-refresh");
        assertTrue(fx(() -> label(node("support-messages"), "Support reply")));
        assertTrue(fx(() -> node("support-send").isDisabled()));
        assertTrue(fx(() -> node("support-reply").isDisabled()));
        closed.set(false);
        click("support-refresh");
        assertFalse(fx(() -> node("support-send").isDisabled()));
    }
}
