package com.aniruddho_roy.delete.delete.api;

import com.aniruddho_roy.delete.delete.storage.TokenStorage;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static com.aniruddho_roy.delete.delete.additional.Constants.*;

public class LlmApi {
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(CONNECT_TIMEOUT_SECONDS)).build();

    /** GET /llms: your models plus active admin-owned (shared) models. Returns a JSON array. */
    public JsonNode listModels() throws Exception {
        return send("GET", "/llms", null);
    }

    /** GET /llms/{id} */
    public JsonNode getModel(long llmId) throws Exception {
        return send("GET", "/llms/" + llmId, null);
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
        return send("POST", "/llms", body);
    }

    /**
     * PUT /llms/{id} (owner only; replaces the settings)
     * name   = null keeps the current display name
     * apiKey = null keeps the current key, "" clears it, anything else replaces it
     */
    public JsonNode updateModel(long llmId, String name, String model, String serverUrl, String apiKey,
                                boolean isActive) throws Exception {
        Map<String, Object> body = new HashMap<>();
        if (name != null) body.put("name", name.trim());
        body.put("model", model);
        body.put("server_url", serverUrl);
        if (apiKey != null) body.put("api_key", apiKey);
        body.put("is_active", isActive);
        return send("PUT", "/llms/" + llmId, body);
    }

    /**
     * DELETE /llms/{id} (owner only).
     * Fails with a 409 message if the model is used by reviews or query history;
     * call updateModel(..., false) to deactivate it instead.
     */
    public void deleteModel(long llmId) throws Exception {
        send("DELETE", "/llms/" + llmId, null);
    }

    // ---------- one shared request method ----------

    private JsonNode send(String method, String path, Map<String, Object> body) throws Exception {
        String token = TokenStorage.getToken(); // <- use your TokenStorage's getter name
        if (token == null || token.isBlank()) {
            throw new Exception("Please sign in first.");
        }

        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(API_SERVER_URL + path))
                .timeout(Duration.ofSeconds(REQUEST_TIMEOUT_SECONDS))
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
        if (status == 403) throw new Exception("Only the owner can change this model.");
        if (status == 404) throw new Exception("Model not found.");
        if (status >= 400) {
            JsonNode detail = data.path("detail");
            if (detail.isArray() && !detail.isEmpty()) detail = detail.get(0).path("msg");
            throw new Exception(detail.isTextual() && !detail.asText().isBlank()
                    ? detail.asText() : "Something Broken when using " + method + " request");
        }
        return data;
    }
}