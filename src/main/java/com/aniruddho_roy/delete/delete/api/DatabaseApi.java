package com.aniruddho_roy.delete.delete.api;

import com.aniruddho_roy.delete.delete.storage.TokenStorage;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static com.aniruddho_roy.delete.delete.additional.Constants.*;

/**
 * Database connections, SQL generation/execution, saved queries and run history.
 * All ids (project, connection, saved query, run, model) are UUID strings.
 */
public class DatabaseApi {
    // generating SQL (LLM call) and running queries can take a while
    private static final int LONG_TIMEOUT_SECONDS = 120;

    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(CONNECT_TIMEOUT_SECONDS)).build();

    // ---------- connections ----------

    /** GET /queries/connections?project_id=... (JSON array) */
    public JsonNode listConnections(String projectId) throws Exception {
        return send("GET", "/queries/connections?project_id=" + enc(projectId), null, REQUEST_TIMEOUT_SECONDS);
    }

    /** POST /queries/connections (MySQL only; host is a hostname/IP, not a URL) */
    public JsonNode createConnection(String projectId, String name, String host, int port,
                                     String databaseName, String userName, String password) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("project_id", projectId);
        body.put("name", name);
        body.put("database_type", "mysql");
        body.put("host", host);
        body.put("port", port);
        body.put("database_name", databaseName);
        body.put("user_name", userName);
        body.put("password", password == null ? "" : password);
        return send("POST", "/queries/connections", body, REQUEST_TIMEOUT_SECONDS);
    }

    /** GET /queries/connections/{id} */
    public JsonNode getConnection(String connectionId) throws Exception {
        return send("GET", "/queries/connections/" + connectionId, null, REQUEST_TIMEOUT_SECONDS);
    }

    /** PUT /queries/connections/{id}. password: null keeps it, "" clears it, otherwise replaces it. */
    public JsonNode updateConnection(String connectionId, String name, String host, int port,
                                     String databaseName, String userName, String password) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("database_type", "mysql");
        body.put("host", host);
        body.put("port", port);
        body.put("database_name", databaseName);
        body.put("user_name", userName);
        if (password != null) body.put("password", password);
        return send("PUT", "/queries/connections/" + connectionId, body, REQUEST_TIMEOUT_SECONDS);
    }

    /** DELETE /queries/connections/{id} (409 if it still has saved queries or runs) */
    public void deleteConnection(String connectionId) throws Exception {
        send("DELETE", "/queries/connections/" + connectionId, null, REQUEST_TIMEOUT_SECONDS);
    }

    /** GET /queries/connections/{id}/schema (also tests that the credentials work) */
    public JsonNode getSchema(String connectionId) throws Exception {
        return send("GET", "/queries/connections/" + connectionId + "/schema", null, LONG_TIMEOUT_SECONDS);
    }

    // ---------- generate and execute ----------

    /** POST .../generate. Returns sql_code, llm_id, cost, usage_limit. Does NOT run the SQL. */
    public JsonNode generateSql(String connectionId, String llmId, String message) throws Exception {
        return send("POST", "/queries/connections/" + connectionId + "/generate",
                Map.of("llm_id", llmId, "message", message), LONG_TIMEOUT_SECONDS);
    }

    /**
     * POST .../execute. Returns a run (check "status": succeeded / failed).
     * llmId is optional attribution, pass null to skip it.
     */
    public JsonNode executeSql(String connectionId, String sqlCode, String llmId) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("sql_code", sqlCode);
        if (llmId != null && !llmId.isBlank()) body.put("llm_id", llmId);
        return send("POST", "/queries/connections/" + connectionId + "/execute", body, LONG_TIMEOUT_SECONDS);
    }

    // ---------- saved queries ----------

    /** GET /queries/connections/{id}/saved (JSON array) */
    public JsonNode listSaved(String connectionId) throws Exception {
        return send("GET", "/queries/connections/" + connectionId + "/saved", null, REQUEST_TIMEOUT_SECONDS);
    }

    /** POST /queries/connections/{id}/saved */
    public JsonNode saveQuery(String connectionId, String name, String description, String sqlCode)
            throws Exception {
        return send("POST", "/queries/connections/" + connectionId + "/saved",
                savedBody(name, description, sqlCode), REQUEST_TIMEOUT_SECONDS);
    }

    /** GET /queries/saved/{id} */
    public JsonNode getSaved(String savedId) throws Exception {
        return send("GET", "/queries/saved/" + savedId, null, REQUEST_TIMEOUT_SECONDS);
    }

    /** PUT /queries/saved/{id} (creator or project owner only) */
    public JsonNode updateSaved(String savedId, String name, String description, String sqlCode)
            throws Exception {
        return send("PUT", "/queries/saved/" + savedId,
                savedBody(name, description, sqlCode), REQUEST_TIMEOUT_SECONDS);
    }

    /** DELETE /queries/saved/{id} (also deletes that query's run history) */
    public void deleteSaved(String savedId) throws Exception {
        send("DELETE", "/queries/saved/" + savedId, null, REQUEST_TIMEOUT_SECONDS);
    }

    /** POST /queries/saved/{id}/execute (no body needed). Returns a run. */
    public JsonNode executeSaved(String savedId) throws Exception {
        return send("POST", "/queries/saved/" + savedId + "/execute", null, LONG_TIMEOUT_SECONDS);
    }

    // ---------- run history ----------

    /**
     * GET /queries/connections/{id}/runs
     * savedQueryId, limit (1-100), offset are all optional: pass null to skip.
     */
    public JsonNode listRuns(String connectionId, String savedQueryId, Integer limit, Integer offset)
            throws Exception {
        StringBuilder path = new StringBuilder("/queries/connections/" + connectionId + "/runs");
        String sep = "?";
        if (savedQueryId != null && !savedQueryId.isBlank()) {
            path.append(sep).append("saved_query_id=").append(enc(savedQueryId));
            sep = "&";
        }
        if (limit != null) {
            path.append(sep).append("limit=").append(limit);
            sep = "&";
        }
        if (offset != null) {
            path.append(sep).append("offset=").append(offset);
        }
        return send("GET", path.toString(), null, REQUEST_TIMEOUT_SECONDS);
    }

    /** GET /queries/runs/{id} (includes result_json) */
    public JsonNode getRun(String runId) throws Exception {
        return send("GET", "/queries/runs/" + runId, null, REQUEST_TIMEOUT_SECONDS);
    }

    // ---------- helpers ----------

    private Map<String, Object> savedBody(String name, String description, String sqlCode) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        if (description != null) body.put("description", description);
        body.put("sql_code", sqlCode);
        return body;
    }

    private String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    // ---------- one shared request method ----------

    private JsonNode send(String method, String path, Map<String, Object> body, int timeoutSeconds)
            throws Exception {
        String token = TokenStorage.getToken(); // <- use your TokenStorage's getter name
        if (token == null || token.isBlank()) {
            throw new Exception("Please sign in first.");
        }

        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(API_SERVER_URL + path))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + token);

        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.method(method, HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        }

        HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        int status = response.statusCode();

        JsonNode data;
        if (response.body() == null || response.body().isBlank()) {
            data = json.createObjectNode(); // empty body is fine on success (e.g. DELETE)
        } else {
            try {
                data = json.readTree(response.body());
            } catch (JsonProcessingException error) {
                throw new Exception("The server returned an invalid response.");
            }
        }

        if (status == 401) throw new Exception("Your session expired. Please sign in again.");
        if (status == 403) throw new Exception("You don't have access to this project or item.");
        if (status == 404) throw new Exception("Not found.");
        if (status == 402) throw new Exception("Not enough AI credits.");
        if (status >= 400) {
            // 409 / 422 / 502 carry useful messages (e.g. "model not configured", "login rejected")
            JsonNode detail = data.path("detail");
            if (detail.isArray() && !detail.isEmpty()) detail = detail.get(0).path("msg");
            throw new Exception(detail.isTextual() && !detail.asText().isBlank()
                    ? detail.asText() : "Something Broken when using " + method + " request");
        }
        return data;
    }
}