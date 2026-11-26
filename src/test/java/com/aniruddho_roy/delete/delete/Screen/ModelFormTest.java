package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.ui.FormField;
import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.stage.Window;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class ModelFormTest extends FrontendTest {
    private final ObjectNode own = obj("id", "own-model", "name", "My Gemini model",
            "model", "gemini-3.5-flash-lite", "server_url", "https://personal.invalid/v1",
            "owner_id", "owner", "is_active", true, "is_shared", false);
    private final ObjectNode shared = obj("id", "shared-model", "name", "Team assistant",
            "model", "team-provider-model", "is_active", true, "is_shared", true);
    private volatile Request write;

    @BeforeEach void modelServer() {
        serve(request -> {
            if (request.method().equals("GET") && request.path().equals("/llms"))
                return json.createArrayNode().add(own).add(shared);
            if (request.method().equals("GET") && request.path().equals("/user/me/credits"))
                return obj("usage_limit", 20);
            write = request;
            return switch (request.method() + " " + request.path()) {
                case "POST /llms", "PUT /llms/own-model" -> own;
                case "POST /queries/connections/connection/generate" -> obj("sql_code", "SELECT * FROM items");
                case "POST /projects/project/repositories/repo/pull-requests/7/analyze" ->
                        obj("analysis", "Sample PR analysis", "cost", 3);
                default -> throw new AssertionError("Unexpected request " + request.method() + " " + request.path());
            };
        });
    }

    @Test void creatingModelSendsFriendlyNameAndProviderModelSeparately() throws Exception {
        show(() -> {
            navigator.loadAIModelsScreen();
            ((Button) node("models-add")).fire();
            ((FormField) node("model-name")).setText("My SQL assistant");
            ((FormField) node("model-id")).setText("gemini-3.5-flash-lite");
            ((FormField) node("model-url")).setText("https://provider.invalid/v1");
            ((FormField) node("model-key")).setText("fixture-key");
            ((Button) node("model-save")).fire();
        });
        assertEquals("POST", write.method());
        assertEquals("/llms", write.path());
        assertEquals("My SQL assistant", write.body().required("name").asText());
        assertEquals("gemini-3.5-flash-lite", write.body().required("model").asText());
        assertEquals("https://provider.invalid/v1", write.body().required("server_url").asText());
        assertEquals("fixture-key", write.body().required("api_key").asText());
        assertTrue(write.body().required("is_active").asBoolean());
    }

    @Test void renamingModelKeepsProviderNameAndStoredApiKey() throws Exception {
        show(() -> {
            navigator.loadAIModelsScreen();
            button(node("models-owned"), "Edit").fire();
            assertEquals("My Gemini model", ((FormField) node("model-name")).getText());
            assertEquals("gemini-3.5-flash-lite", ((FormField) node("model-id")).getText());
            assertEquals("", ((FormField) node("model-key")).getText());
            ((FormField) node("model-name")).setText("Renamed");
            ((Button) node("model-save")).fire();
        });
        assertEquals("PUT", write.method());
        assertEquals("/llms/own-model", write.path());
        assertEquals("Renamed", write.body().required("name").asText());
        assertEquals("gemini-3.5-flash-lite", write.body().required("model").asText());
        assertFalse(write.body().has("api_key"), "Omit the key when the edit field is blank");
    }

    @Test void usersCanInspectAndManageOnlyTheirOwnModels() throws Exception {
        show(() -> {
            navigator.loadAIModelsScreen();
            Node ownedList = node("models-owned");
            Platform.runLater(() -> button(ownedList, "View details").fire());
            assertNotNull(button(ownedList, "Edit"));
            Node sharedList = node("models-system");
            String labels = nodes(sharedList).filter(Label.class::isInstance).map(Label.class::cast)
                    .map(Label::getText).collect(Collectors.joining(" "));
            assertTrue(labels.contains("Team assistant"));
            assertFalse(labels.contains("https://personal.invalid/v1"));
            assertFalse(nodes(sharedList).anyMatch(Button.class::isInstance),
                    "Shared models should have no details or editing actions");
        });
        await(() -> modelDetails() != null);
        show(() -> {
            DialogPane details = modelDetails();
            try {
                assertEquals("My Gemini model", details.getHeaderText());
                assertTrue(details.getContentText().contains("gemini-3.5-flash-lite"));
                assertTrue(details.getContentText().contains("https://personal.invalid/v1"));
            } finally {
                ((Button) details.lookupButton(ButtonType.CLOSE)).fire();
            }
        });
    }

    private static DialogPane modelDetails() {
        return Window.getWindows().stream().filter(Window::isShowing)
                .map(window -> window.getScene().getRoot())
                .filter(DialogPane.class::isInstance).map(DialogPane.class::cast)
                .findFirst().orElse(null);
    }

    @Test void sqlGenerationUsesTheSelectedPersonalModelId() throws Exception {
        show(() -> {
            navigator.loadSQLWorkspaceScreen("project", "Test project", "connection", "Test database");
            selectModel("sql-model", "My Gemini model (free)");
            ((TextField) node("sql-request")).setText("List sample items");
            ((Button) node("sql-generate")).fire();
            assertEquals("SELECT * FROM items", ((TextArea) node("sql-editor")).getText());
        });
        assertEquals("/queries/connections/connection/generate", write.path());
        assertEquals("own-model", write.body().required("llm_id").asText());
        assertEquals("List sample items", write.body().required("message").asText());
    }

    @Test void prAnalysisUsesTheSelectedSharedModelId() throws Exception {
        show(() -> navigator.loadPullRequestAnalysisScreen("project", "repo", "Backend", 7, "Test PR"));
        await(() -> stage.getScene().lookup("#pr-analysis-model") != null);
        show(() -> {
            selectModel("pr-analysis-model", "Team assistant (3 credits)");
            ((Button) node("pr-analysis-run")).fire();
        });
        await(() -> stage.getScene().lookup("#pulls-result") != null);
        assertEquals("Sample PR analysis", fx(() -> ((TextArea) node("pulls-result")).getText()));
        assertEquals("/projects/project/repositories/repo/pull-requests/7/analyze", write.path());
        assertEquals("shared-model", write.body().required("llm_id").asText());
    }

    private static void selectModel(String id, String label) {
        ComboBox<?> picker = (ComboBox<?>) node(id);
        int selected = picker.getItems().stream().map(Object::toString).toList().indexOf(label);
        assertTrue(selected >= 0, "Missing model choice " + label);
        picker.getSelectionModel().select(selected);
    }
}
