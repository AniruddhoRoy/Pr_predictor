package com.aniruddho_roy.delete.delete.api;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static com.aniruddho_roy.delete.delete.api.ApiRequest.page;
import static com.aniruddho_roy.delete.delete.api.ApiRequest.send;

public class TaskApi {
    /** A null project ID lists private tasks. All filters are optional. */
    public JsonNode listTasks(String projectId, String status, Integer limit, Integer offset) throws Exception {
        String path = "/task";
        if (projectId != null && !projectId.isBlank()) {
            path += "?project_id=" + URLEncoder.encode(projectId, StandardCharsets.UTF_8);
        }
        if (status != null && !status.isBlank()) {
            path += (path.contains("?") ? "&" : "?") + "status=" + URLEncoder.encode(status, StandardCharsets.UTF_8);
        }
        return send("GET", page(path, limit, offset), null);
    }

    public JsonNode createTask(String projectId, String title, String description, String status,
                               String priority, String repoId, String assigneeId) throws Exception {
        Map<String, String> body = taskBody(title, description, status, priority, repoId, assigneeId);
        if (projectId != null) body.put("project_id", projectId);
        return send("POST", "/task", body);
    }

    public JsonNode getTask(String taskId) throws Exception {
        return send("GET", "/task/" + taskId, null);
    }

    public JsonNode updateTask(String taskId, String title, String description, String status,
                               String priority, String repoId, String assigneeId) throws Exception {
        return send("PUT", "/task/" + taskId, taskBody(title, description, status, priority, repoId, assigneeId));
    }

    public void deleteTask(String taskId) throws Exception {
        send("DELETE", "/task/" + taskId, null);
    }

    private Map<String, String> taskBody(String title, String description, String status,
                                         String priority, String repoId, String assigneeId) {
        Map<String, String> body = new HashMap<>();
        body.put("title", title);
        body.put("description", description);
        body.put("repo_id", repoId);
        body.put("assignee_id", assigneeId);
        if (status != null) body.put("status", status);
        if (priority != null) body.put("priority", priority);
        return body;
    }
}
