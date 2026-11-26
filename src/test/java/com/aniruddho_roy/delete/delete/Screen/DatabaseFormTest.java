package com.aniruddho_roy.delete.delete.Screen;

import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseFormTest extends FrontendTest {
    private final CopyOnWriteArrayList<Request> writes = new CopyOnWriteArrayList<>();

    @BeforeEach void openConnections() throws Exception {
        ObjectNode connection = obj("id", "connection", "created_by", "owner", "name", "Existing database",
                "host", "db.example.com", "port", 3306, "database_name", "reports", "user_name", "analyst");
        serve(request -> {
            return switch (request.method() + " " + request.path()) {
                case "GET /auth/me" -> obj("id", "owner");
                case "GET /projects/project" -> obj("owner_id", "owner");
                case "GET /queries/connections" -> {
                    assertEquals("project_id=project", request.query());
                    yield json.createArrayNode().add(connection);
                }
                case "POST /queries/connections", "PUT /queries/connections/connection" -> {
                    writes.add(request);
                    connection.setAll((ObjectNode) request.body());
                    connection.remove("password");
                    yield connection;
                }
                default -> throw new AssertionError("Unexpected request " + request.path());
            };
        });
        show(() -> navigator.loadDatabaseConnectionsScreen("project", "Example project"));
    }

    private TextField field(String id) {
        return nodes(node("db-" + id)).filter(TextField.class::isInstance)
                .map(TextField.class::cast).findFirst().orElseThrow();
    }

    private void openNew() throws Exception {
        show(() -> {
            ((Button) node("db-add")).fire();
            field("name").setText("External database");
            field("host").setText("mysql.example.org");
            field("database").setText("analytics");
            field("user").setText("report_user");
        });
    }

    private void openEdit() throws Exception {
        show(() -> button(node("db-list"), "Edit").fire());
    }

    private void submitPort(String text) throws Exception {
        show(() -> {
            TextField port = field("port");
            assertTrue(port.isEditable());
            port.requestFocus();
            port.selectAll();
            port.replaceSelection(text);
            ((Button) node("db-save")).fire();
        });
    }

    @Test void createSendsTypedPortAndCustomCredentials() throws Exception {
        openNew();
        assertEquals("3306", fx(() -> field("port").getText()));
        show(() -> field("password").setText("fixture-password"));
        submitPort("26458");
        assertEquals(1, writes.size());
        Request write = writes.getFirst();
        assertEquals("POST", write.method());
        assertEquals("/queries/connections", write.path());
        assertEquals(obj("name", "External database", "database_type", "mysql", "project_id", "project",
                "host", "mysql.example.org", "port", 26458, "database_name", "analytics",
                "user_name", "report_user", "password", "fixture-password"), write.body());
        assertNotNull(fx(() -> node("db-list")));
    }

    @Test void editSendsNewPortAndKeepsStoredPasswordUnlessCleared() throws Exception {
        openEdit();
        assertEquals("3306", fx(() -> field("port").getText()));
        show(() -> {
            field("host").setText("warehouse.example.org");
            field("database").setText("archive");
            field("user").setText("reader");
        });
        submitPort("3309");
        assertEquals(1, writes.size());
        Request write = writes.getFirst();
        assertEquals("PUT", write.method());
        assertEquals("/queries/connections/connection", write.path());
        assertEquals(obj("name", "Existing database", "database_type", "mysql", "host", "warehouse.example.org",
                "port", 3309, "database_name", "archive", "user_name", "reader"), write.body());

        openEdit();
        show(() -> {
            ((CheckBox) node("db-clear-password")).fire();
            assertTrue(field("password").isDisabled());
            ((Button) node("db-save")).fire();
        });
        assertEquals(2, writes.size());
        assertEquals("", writes.getLast().body().required("password").asText());
    }

    @Test void invalidPortsShowAnErrorAndDoNotWrite() throws Exception {
        openNew();
        for (String invalid : new String[] {"", "0", "65536", "-1", "abc", "3306.5", "99999999999999999"}) {
            submitPort(invalid);
            assertTrue(writes.isEmpty(), "Unexpected write for port " + invalid);
            assertEquals(invalid, fx(() -> field("port").getText()));
            assertTrue(fx(() -> node("db-error").isVisible()));
            assertEquals("Enter a port from 1 to 65535.", fx(() -> ((Label) node("db-error")).getText()));
        }
    }

    @Test void lowestAndHighestValidPortsAreSaved() throws Exception {
        openNew();
        submitPort("1");
        openEdit();
        submitPort("65535");
        assertEquals(2, writes.size());
        assertEquals(1, writes.getFirst().body().required("port").asInt());
        assertEquals(65535, writes.getLast().body().required("port").asInt());
    }
}
