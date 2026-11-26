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
 * Projects, members, join codes, repositories and pull requests.
 * All ids are UUID strings, except pullNumber which is a plain int.
 * Optional values can be passed as null and are then left out of the request.
 */
public class ProjectApi {
    // GitHub fetching and AI analysis can be slow
    private static final int LONG_TIMEOUT_SECONDS = 180;

    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(CONNECT_TIMEOUT_SECONDS)).build();

    // ---------- projects ----------

    /** GET /projects (JSON array of your projects) */
    public JsonNode listProjects() throws Exception {
        return send("GET", "/projects", null, REQUEST_TIMEOUT_SECONDS);
    }

    /**
     * POST /projects
     * status: planned | active | on_hold | completed | archived (null = server default "planned")
     * startDate / deadline: "YYYY-MM-DD" or null
     */
    public JsonNode createProject(String name, String description, String status, String startDate,
                                  String deadline) throws Exception {
        return send("POST", "/projects", projectBody(name, description, status, startDate, deadline),
                REQUEST_TIMEOUT_SECONDS);
    }

    /** GET /projects/{id} */
    public JsonNode getProject(String projectId) throws Exception {
        return send("GET", "/projects/" + projectId, null, REQUEST_TIMEOUT_SECONDS);
    }

    /** PUT /projects/{id} (owner only; replaces the fields, omitted optional ones go back to defaults) */
    public JsonNode updateProject(String projectId, String name, String description, String status,
                                  String startDate, String deadline) throws Exception {
        return send("PUT", "/projects/" + projectId, projectBody(name, description, status, startDate, deadline),
                REQUEST_TIMEOUT_SECONDS);
    }

    /** DELETE /projects/{id} (owner only; removes everything inside the project) */
    public void deleteProject(String projectId) throws Exception {
        send("DELETE", "/projects/" + projectId, null, REQUEST_TIMEOUT_SECONDS);
    }

    // ---------- members ----------

    /** GET /projects/{id}/users?q=... (owner only; up to 50 users who are not members yet) */
    public JsonNode searchUsers(String projectId, String search) throws Exception {
        return send("GET", "/projects/" + projectId + "/users?q=" + enc(search == null ? "" : search.trim()),
                null, REQUEST_TIMEOUT_SECONDS);
    }

    /** GET /projects/{id}/members */
    public JsonNode listMembers(String projectId) throws Exception {
        return send("GET", "/projects/" + projectId + "/members", null, REQUEST_TIMEOUT_SECONDS);
    }

    /** POST /projects/{id}/members (owner only; 409 if already a member) */
    public JsonNode addMember(String projectId, String userId) throws Exception {
        return send("POST", "/projects/" + projectId + "/members", Map.of("user_id", userId),
                REQUEST_TIMEOUT_SECONDS);
    }

    /** DELETE /projects/{id}/members/{userId} (owner only; the owner cannot be removed) */
    public void removeMember(String projectId, String userId) throws Exception {
        send("DELETE", "/projects/" + projectId + "/members/" + userId, null, REQUEST_TIMEOUT_SECONDS);
    }

    // ---------- join codes ----------

    /** GET /projects/{id}/join-codes (owner only) */
    public JsonNode listJoinCodes(String projectId) throws Exception {
        return send("GET", "/projects/" + projectId + "/join-codes", null, REQUEST_TIMEOUT_SECONDS);
    }

    /** POST /projects/{id}/join-codes. status: "active" or "inactive" */
    public JsonNode createJoinCode(String projectId, String code, String status) throws Exception {
        return send("POST", "/projects/" + projectId + "/join-codes",
                Map.of("code", code, "status", status), REQUEST_TIMEOUT_SECONDS);
    }

    /** PUT /projects/{id}/join-codes/{codeId}. Pass null for whatever you don't want to change. */
    public JsonNode updateJoinCode(String projectId, String codeId, String code, String status) throws Exception {
        Map<String, Object> body = new HashMap<>();
        if (code != null) body.put("code", code);
        if (status != null) body.put("status", status);
        return send("PUT", "/projects/" + projectId + "/join-codes/" + codeId, body, REQUEST_TIMEOUT_SECONDS);
    }

    /** POST /projects/join (any logged-in user; codes are case-sensitive) */
    public JsonNode joinProject(String code) throws Exception {
        return send("POST", "/projects/join", Map.of("code", code.trim()), REQUEST_TIMEOUT_SECONDS);
    }

    // ---------- repositories ----------

    /** GET /projects/{id}/repositories */
    public JsonNode listRepositories(String projectId) throws Exception {
        return send("GET", "/projects/" + projectId + "/repositories", null, REQUEST_TIMEOUT_SECONDS);
    }

    /** POST /projects/{id}/repositories (owner only). repoUrl: https://github.com/owner/repo. branch null = main */
    public JsonNode addRepository(String projectId, String name, String repoUrl, String defaultBranch)
            throws Exception {
        return send("POST", "/projects/" + projectId + "/repositories",
                repoBody(name, repoUrl, defaultBranch), REQUEST_TIMEOUT_SECONDS);
    }

    /** GET /projects/{id}/repositories/{repoId} */
    public JsonNode getRepository(String projectId, String repoId) throws Exception {
        return send("GET", "/projects/" + projectId + "/repositories/" + repoId, null, REQUEST_TIMEOUT_SECONDS);
    }

    /** PUT /projects/{id}/repositories/{repoId} (owner only) */
    public JsonNode updateRepository(String projectId, String repoId, String name, String repoUrl,
                                     String defaultBranch) throws Exception {
        return send("PUT", "/projects/" + projectId + "/repositories/" + repoId,
                repoBody(name, repoUrl, defaultBranch), REQUEST_TIMEOUT_SECONDS);
    }

    /** DELETE /projects/{id}/repositories/{repoId} (owner only; 409 if it still has tasks/reviews) */
    public void deleteRepository(String projectId, String repoId) throws Exception {
        send("DELETE", "/projects/" + projectId + "/repositories/" + repoId, null, REQUEST_TIMEOUT_SECONDS);
    }

    // ---------- pull requests ----------

    /**
     * GET .../pull-requests : one page of open PRs, newest first.
     * page starts at 1, limit is 1-100. Pass null for the server defaults (page 1, limit 50).
     */
    public JsonNode listPullRequests(String projectId, String repoId, Integer page, Integer limit)
            throws Exception {
        StringBuilder path = new StringBuilder(
                "/projects/" + projectId + "/repositories/" + repoId + "/pull-requests");
        String sep = "?";
        if (page != null) {
            path.append(sep).append("page=").append(page);
            sep = "&";
        }
        if (limit != null) {
            path.append(sep).append("limit=").append(limit);
        }
        return send("GET", path.toString(), null, LONG_TIMEOUT_SECONDS);
    }

    /**
     * POST .../pull-requests/{number}/analyze
     * Returns analysis, number, url, head_sha, llm_id, cost, usage_limit, warnings, ...
     */
    public JsonNode analyzePullRequest(String projectId, String repoId, int pullNumber, String llmId)
            throws Exception {
        return send("POST",
                "/projects/" + projectId + "/repositories/" + repoId + "/pull-requests/" + pullNumber + "/analyze",
                Map.of("llm_id", llmId), LONG_TIMEOUT_SECONDS);
    }

    // ---------- helpers ----------

    private Map<String, Object> projectBody(String name, String description, String status, String startDate,
                                            String deadline) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        if (description != null) body.put("description", description);
        if (status != null) body.put("status", status);
        if (startDate != null) body.put("start_date", startDate);
        if (deadline != null) body.put("deadline", deadline);
        return body;
    }

    private Map<String, Object> repoBody(String name, String repoUrl, String defaultBranch) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("repo_url", repoUrl);
        if (defaultBranch != null && !defaultBranch.isBlank()) body.put("default_branch", defaultBranch);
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
        if (status == 402) throw new Exception("Not enough AI credits.");
        if (status >= 400) {
            // server messages are useful here (409 duplicate/changed PR, 413 PR too large, "model not configured")
            JsonNode detail = data.path("detail");
            if (detail.isArray() && !detail.isEmpty()) detail = detail.get(0).path("msg");
            if (detail.isTextual() && !detail.asText().isBlank()) throw new Exception(detail.asText());
            if (status == 403) throw new Exception("You don't have permission to do that in this project.");
            if (status == 404) throw new Exception("Not found.");
            throw new Exception("Something Broken when using " + method + " request");
        }
        return data;
    }
}