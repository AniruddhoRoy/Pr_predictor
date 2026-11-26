package com.aniruddho_roy.delete.delete.Screen;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.*;

/** Optional checks against the explicitly configured disposable backend and its seeded accounts. */
@EnabledIfEnvironmentVariable(named = "WORKSPACE_TEST_URL", matches = ".+")
class LiveBackendTest {
    private static final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private static final ObjectMapper json = new ObjectMapper();

    private static String env(String suffix) {
        return System.getenv("WORKSPACE_TEST_" + suffix);
    }

    @BeforeAll static void requireFixtures() {
        for (String name : List.of("OWNER_TOKEN", "MEMBER_TOKEN", "ADMIN_TOKEN", "OWNER_ID", "PROJECT",
                "CONNECTION", "PRIVATE_MODEL", "SHARED_MODEL", "SAVED_QUERY", "REPOSITORY")) {
            assertTrue(env(name) != null && !env(name).isBlank(), "Missing WORKSPACE_TEST_" + name);
        }
    }

    private static JsonNode request(String actor, String method, String path, Map<String, ?> body, int status) throws Exception {
        var url = URI.create(env("URL").replaceFirst("/+$", "") + path);
        var payload = body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body));
        var request = HttpRequest.newBuilder(url).timeout(Duration.ofSeconds(150))
                .header("Authorization", "Bearer " + env(actor + "_TOKEN")).header("Content-Type", "application/json")
                .method(method, payload).build();
        var response = http.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(status, response.statusCode(), method + " " + path);
        return json.readTree(response.body());
    }

    private static JsonNode get(String actor, String path) throws Exception {
        return request(actor, "GET", path, null, 200);
    }

    private static long credits() throws Exception {
        return get("OWNER", "/user/me/credits").required("usage_limit").asLong();
    }

    @Test void privateTasksAndAdminActionsRespectRoles() throws Exception {
        String task = request("OWNER", "POST", "/task", Map.of("title", "Private fixture task"), 201).required("id").asText();
        try {
            request("MEMBER", "GET", "/task/" + task, null, 404);
            var updated = request("OWNER", "PUT", "/task/" + task, Map.of("title", "Private fixture task", "status", "done"), 200);
            assertTrue(updated.hasNonNull("completed_at"));
        } finally {
            request("OWNER", "DELETE", "/task/" + task, null, 200);
        }
        request("MEMBER", "POST", "/task", Map.of("title", "Member request", "project_id", env("PROJECT")), 403);
        request("OWNER", "GET", "/admin/me", null, 403);
        assertTrue(get("ADMIN", "/admin/me").required("is_admin").asBoolean());
    }

    @Test void modelPrivacyCreditAccountingAndSavedResults() throws Exception {
        String connection = "/queries/connections/" + env("CONNECTION");
        String analyze = "/projects/" + env("PROJECT") + "/repositories/" + env("REPOSITORY") + "/pull-requests/1/analyze";
        var shared = get("OWNER", "/llms/" + env("SHARED_MODEL"));
        assertTrue(shared.required("is_shared").asBoolean());
        for (String field : List.of("owner_id", "server_url", "api_key", "created_at", "updated_at"))
            assertFalse(shared.has(field), field);
        var personal = get("OWNER", "/llms/" + env("PRIVATE_MODEL"));
        assertEquals(env("OWNER_ID"), personal.required("owner_id").asText());
        assertFalse(personal.has("api_key"));
        request("OWNER", "POST", "/llms/" + env("PRIVATE_MODEL") + "/use", Map.of("message", "Hi"), 404);

        long before = credits();
        var beforeSummary = get("OWNER", "/user/me/summary");
        var sharedRequest = Map.of("message", "List sample items", "llm_id", env("SHARED_MODEL"));
        var privateRequest = Map.of("message", "List sample items", "llm_id", env("PRIVATE_MODEL"));
        request("OWNER", "POST", connection + "/generate", sharedRequest, 200);
        assertEquals(before - 3, credits());
        var generated = request("OWNER", "POST", connection + "/generate", privateRequest, 200);
        assertTrue(generated.required("sql_code").asText().contains("demo_items"));
        assertEquals(before - 3, credits());
        var ownRun = request("OWNER", "POST", connection + "/execute", Map.of("sql_code", "SELECT * FROM demo_items"), 201);
        assertEquals("succeeded", ownRun.required("status").asText());
        assertEquals(2, ownRun.required("result_json").required("row_count").asInt());
        var run = request("MEMBER", "POST", "/queries/saved/" + env("SAVED_QUERY") + "/execute", null, 201);
        assertEquals("succeeded", run.required("status").asText());
        assertEquals(2, run.required("result_json").required("row_count").asInt());
        var history = get("OWNER", connection + "/runs?saved_query_id=" + env("SAVED_QUERY"));
        assertTrue(StreamSupport.stream(history.spliterator(), false).anyMatch(r -> r.path("id").equals(run.path("id"))));

        var analysis = request("OWNER", "POST", analyze, Map.of("llm_id", env("PRIVATE_MODEL")), 200);
        assertFalse(analysis.required("analysis").asText().isBlank());
        var summary = get("OWNER", "/user/me/summary");
        for (String key : List.of("pr_analyses", "query_runs", "successful_queries"))
            assertEquals(beforeSummary.required(key).asLong() + 1, summary.required(key).asLong(), key);
        request("MEMBER", "POST", connection + "/generate", sharedRequest, 402);
        request("MEMBER", "POST", analyze, Map.of("llm_id", env("SHARED_MODEL")), 402);

        var unavailable = request("ADMIN", "POST", "/llms", Map.of("model", "unavailable-test-model",
                "server_url", "http://127.0.0.1:1", "api_key", ""), 201).required("id").asText();
        try {
            long balance = credits();
            request("OWNER", "POST", analyze, Map.of("llm_id", unavailable), 502);
            assertEquals(balance, credits());
            assertEquals(summary.required("pr_analyses"), get("OWNER", "/user/me/summary").required("pr_analyses"));
        } finally {
            request("ADMIN", "DELETE", "/llms/" + unavailable, null, 200);
        }
    }
}
