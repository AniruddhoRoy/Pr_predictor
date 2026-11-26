package com.aniruddho_roy.delete.delete.api;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.Map;

import static com.aniruddho_roy.delete.delete.api.ApiRequest.sendAuthenticated;

public class LlmApi {
    /** GET /llms: your models plus active admin-owned (shared) models. Returns a JSON array. */
    public JsonNode listModels() throws Exception {
        return sendAuthenticated("GET", "/llms", null);
    }

    /** GET /llms/{id} */
    public JsonNode getModel(long llmId) throws Exception {
        return getModel(Long.toString(llmId));
    }

    public JsonNode getModel(String llmId) throws Exception {
        return sendAuthenticated("GET", "/llms/" + llmId, null);
    }

    /**
     * POST /llms
     * name    = display name (null/blank -> server uses the model id as the name)
     * model   = exact provider id, e.g. "gemini-3.5-flash-lite"
     * apiKey  = null or "" for local servers that need no key
     */
    public JsonNode createModel(String name, String model, String serverUrl, String apiKey, boolean isActive)
            throws Exception {
        Map<String, Object> body = new HashMap<>();
        if (name != null && !name.isBlank()) body.put("name", name.trim());
        body.put("model", model);
        body.put("server_url", serverUrl);
        body.put("api_key", apiKey == null ? "" : apiKey);
        body.put("is_active", isActive);
        return sendAuthenticated("POST", "/llms", body);
    }

    /**
     * PUT /llms/{id} (owner only; replaces the settings)
     * name   = null keeps the current display name
     * apiKey = null keeps the current key, "" clears it, anything else replaces it
     */
    public JsonNode updateModel(long llmId, String name, String model, String serverUrl, String apiKey,
                                boolean isActive) throws Exception {
        return updateModel(Long.toString(llmId), name, model, serverUrl, apiKey, isActive);
    }

    public JsonNode updateModel(String llmId, String name, String model, String serverUrl, String apiKey,
                                boolean isActive) throws Exception {
        Map<String, Object> body = new HashMap<>();
        if (name != null) body.put("name", name.trim());
        body.put("model", model);
        body.put("server_url", serverUrl);
        if (apiKey != null) body.put("api_key", apiKey);
        body.put("is_active", isActive);
        return sendAuthenticated("PUT", "/llms/" + llmId, body);
    }

    /**
     * DELETE /llms/{id} (owner only).
     * Fails with a 409 message if the model is used by reviews or query history;
     * call updateModel(..., false) to deactivate it instead.
     */
    public void deleteModel(long llmId) throws Exception {
        deleteModel(Long.toString(llmId));
    }

    public void deleteModel(String llmId) throws Exception {
        sendAuthenticated("DELETE", "/llms/" + llmId, null);
    }
}
