package com.aniruddho_roy.delete.delete.api;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static com.aniruddho_roy.delete.delete.api.ApiRequest.page;
import static com.aniruddho_roy.delete.delete.api.ApiRequest.sendAuthenticated;

/**
 * Database connections, SQL generation/execution, saved queries and run history.
 * Project, connection, run and model IDs are UUID strings. Saved query IDs are numeric.
 */
public class DatabaseApi {
    // generating SQL (LLM call) and running queries can take a while
    private static final int LONG_TIMEOUT_SECONDS = 120;

    // ---------- connections ----------

    /** GET /queries/connections?project_id=... (JSON array) */
    public JsonNode listConnections(String projectId) throws Exception {
        return sendAuthenticated("GET", "/queries/connections?project_id=" + enc(projectId), null);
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
        return sendAuthenticated("POST", "/queries/connections", body);
    }

    /** GET /queries/connections/{id} */
    public JsonNode getConnection(String connectionId) throws Exception {
        return sendAuthenticated("GET", "/queries/connections/" + connectionId, null);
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
        return sendAuthenticated("PUT", "/queries/connections/" + connectionId, body);
    }

    /** DELETE /queries/connections/{id} (409 if it still has saved queries or runs) */
    public void deleteConnection(String connectionId) throws Exception {
        sendAuthenticated("DELETE", "/queries/connections/" + connectionId, null);
    }

    /** GET /queries/connections/{id}/schema (also tests that the credentials work) */
    public JsonNode getSchema(String connectionId) throws Exception {
        return sendAuthenticated("GET", "/queries/connections/" + connectionId + "/schema", null, LONG_TIMEOUT_SECONDS);
    }

    // ---------- generate and execute ----------

    /** POST .../generate. Returns sql_code, llm_id, cost, usage_limit. Does NOT run the SQL. */
    public JsonNode generateSql(String connectionId, String llmId, String message) throws Exception {
        return sendAuthenticated("POST", "/queries/connections/" + connectionId + "/generate",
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
        return sendAuthenticated("POST", "/queries/connections/" + connectionId + "/execute", body, LONG_TIMEOUT_SECONDS);
    }

    // ---------- saved queries ----------

    /** GET /queries/connections/{id}/saved (JSON array) */
    public JsonNode listSaved(String connectionId) throws Exception {
        return sendAuthenticated("GET", "/queries/connections/" + connectionId + "/saved", null);
    }

    /** POST /queries/connections/{id}/saved */
    public JsonNode saveQuery(String connectionId, String name, String description, String sqlCode)
            throws Exception {
        return sendAuthenticated("POST", "/queries/connections/" + connectionId + "/saved",
                savedBody(name, description, sqlCode));
    }

    /** GET /queries/saved/{id} */
    public JsonNode getSaved(String savedId) throws Exception {
        return sendAuthenticated("GET", "/queries/saved/" + savedId, null);
    }

    /** PUT /queries/saved/{id} (creator or project owner only) */
    public JsonNode updateSaved(String savedId, String name, String description, String sqlCode)
            throws Exception {
        return sendAuthenticated("PUT", "/queries/saved/" + savedId,
                savedBody(name, description, sqlCode));
    }

    /** DELETE /queries/saved/{id} (also deletes that query's run history) */
    public void deleteSaved(String savedId) throws Exception {
        sendAuthenticated("DELETE", "/queries/saved/" + savedId, null);
    }

    /** POST /queries/saved/{id}/execute (no body needed). Returns a run. */
    public JsonNode executeSaved(String savedId) throws Exception {
        return sendAuthenticated("POST", "/queries/saved/" + savedId + "/execute", null, LONG_TIMEOUT_SECONDS);
    }

    // ---------- run history ----------

    /**
     * GET /queries/connections/{id}/runs
     * savedQueryId, limit (1-100), offset are all optional: pass null to skip.
     */
    public JsonNode listRuns(String connectionId, String savedQueryId, Integer limit, Integer offset)
            throws Exception {
        String path = "/queries/connections/" + connectionId + "/runs";
        if (savedQueryId != null && !savedQueryId.isBlank()) path += "?saved_query_id=" + enc(savedQueryId);
        return sendAuthenticated("GET", page(path, limit, offset), null);
    }

    /** GET /queries/runs/{id} (includes result_json) */
    public JsonNode getRun(String runId) throws Exception {
        return sendAuthenticated("GET", "/queries/runs/" + runId, null);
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
}
