package com.aniruddho_roy.delete.delete.api;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static com.aniruddho_roy.delete.delete.api.ApiRequest.sendAuthenticated;

/**
 * Projects, members, join codes, repositories and pull requests.
 * Project, repository and user IDs are UUIDs. Join-code IDs and pull numbers are integers.
 * Optional values can be passed as null and are then left out of the request.
 */
public class ProjectApi {
    // GitHub fetching and AI analysis can be slow
    private static final int LONG_TIMEOUT_SECONDS = 180;

    // ---------- projects ----------

    /** GET /projects (JSON array of your projects) */
    public JsonNode listProjects() throws Exception {
        return sendAuthenticated("GET", "/projects", null);
    }

    /**
     * POST /projects
     * status: planned | active | on_hold | completed | archived (null = server default "planned")
     * startDate / deadline: "YYYY-MM-DD" or null
     */
    public JsonNode createProject(String name, String description, String status, String startDate,
                                  String deadline) throws Exception {
        return sendAuthenticated("POST", "/projects", projectBody(name, description, status, startDate, deadline));
    }

    /** GET /projects/{id} */
    public JsonNode getProject(String projectId) throws Exception {
        return sendAuthenticated("GET", "/projects/" + projectId, null);
    }

    /** PUT /projects/{id} (owner only; replaces the fields, omitted optional ones go back to defaults) */
    public JsonNode updateProject(String projectId, String name, String description, String status,
                                  String startDate, String deadline) throws Exception {
        return sendAuthenticated("PUT", "/projects/" + projectId, projectBody(name, description, status, startDate, deadline));
    }

    /** DELETE /projects/{id} (owner only; removes everything inside the project) */
    public void deleteProject(String projectId) throws Exception {
        sendAuthenticated("DELETE", "/projects/" + projectId, null);
    }

    // ---------- members ----------

    /** GET /projects/{id}/users?q=... (owner only; up to 50 users who are not members yet) */
    public JsonNode searchUsers(String projectId, String search) throws Exception {
        return sendAuthenticated("GET", "/projects/" + projectId + "/users?q=" + enc(search == null ? "" : search.trim()),
                null);
    }

    /** GET /projects/{id}/members */
    public JsonNode listMembers(String projectId) throws Exception {
        return sendAuthenticated("GET", "/projects/" + projectId + "/members", null);
    }

    /** POST /projects/{id}/members (owner only; 409 if already a member) */
    public JsonNode addMember(String projectId, String userId) throws Exception {
        return sendAuthenticated("POST", "/projects/" + projectId + "/members", Map.of("user_id", userId));
    }

    /** DELETE /projects/{id}/members/{userId} (owner only; the owner cannot be removed) */
    public void removeMember(String projectId, String userId) throws Exception {
        sendAuthenticated("DELETE", "/projects/" + projectId + "/members/" + userId, null);
    }

    // ---------- join codes ----------

    /** GET /projects/{id}/join-codes (owner only) */
    public JsonNode listJoinCodes(String projectId) throws Exception {
        return sendAuthenticated("GET", "/projects/" + projectId + "/join-codes", null);
    }

    /** POST /projects/{id}/join-codes. status: "active" or "inactive" */
    public JsonNode createJoinCode(String projectId, String code, String status) throws Exception {
        return sendAuthenticated("POST", "/projects/" + projectId + "/join-codes",
                Map.of("code", code, "status", status == null ? "active" : status));
    }

    /** PUT /projects/{id}/join-codes/{codeId}. Supply the code text. Omitting status uses the backend default, active. */
    public JsonNode updateJoinCode(String projectId, String codeId, String code, String status) throws Exception {
        Map<String, Object> body = new HashMap<>();
        if (code != null) body.put("code", code);
        if (status != null) body.put("status", status);
        return sendAuthenticated("PUT", "/projects/" + projectId + "/join-codes/" + codeId, body);
    }

    /** POST /projects/join (any logged-in user; codes are case-sensitive) */
    public JsonNode joinProject(String code) throws Exception {
        return sendAuthenticated("POST", "/projects/join", Map.of("code", code.trim()));
    }

    // ---------- repositories ----------

    /** GET /projects/{id}/repositories */
    public JsonNode listRepositories(String projectId) throws Exception {
        return sendAuthenticated("GET", "/projects/" + projectId + "/repositories", null);
    }

    /** POST /projects/{id}/repositories (owner only). repoUrl: https://github.com/owner/repo. branch null = main */
    public JsonNode addRepository(String projectId, String name, String repoUrl, String defaultBranch)
            throws Exception {
        return sendAuthenticated("POST", "/projects/" + projectId + "/repositories",
                repoBody(name, repoUrl, defaultBranch));
    }

    /** GET /projects/{id}/repositories/{repoId} */
    public JsonNode getRepository(String projectId, String repoId) throws Exception {
        return sendAuthenticated("GET", "/projects/" + projectId + "/repositories/" + repoId, null);
    }

    /** PUT /projects/{id}/repositories/{repoId} (owner only) */
    public JsonNode updateRepository(String projectId, String repoId, String name, String repoUrl,
                                     String defaultBranch) throws Exception {
        return sendAuthenticated("PUT", "/projects/" + projectId + "/repositories/" + repoId,
                repoBody(name, repoUrl, defaultBranch));
    }

    /** DELETE /projects/{id}/repositories/{repoId} (owner only; 409 if it still has tasks/reviews) */
    public void deleteRepository(String projectId, String repoId) throws Exception {
        sendAuthenticated("DELETE", "/projects/" + projectId + "/repositories/" + repoId, null);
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
        return sendAuthenticated("GET", path.toString(), null, LONG_TIMEOUT_SECONDS);
    }

    /**
     * POST .../pull-requests/{number}/analyze
     * Returns analysis, number, url, head_sha, llm_id, cost, usage_limit, warnings, ...
     */
    public JsonNode analyzePullRequest(String projectId, String repoId, int pullNumber, String llmId)
            throws Exception {
        return sendAuthenticated("POST",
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
}
