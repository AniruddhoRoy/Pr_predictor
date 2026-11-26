package com.aniruddho_roy.delete.delete.api;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.HashMap;
import java.util.Map;

import static com.aniruddho_roy.delete.delete.api.ApiRequest.send;

/** Admin operations for the PR and SQL prompts. */
public class PromptApi {
    public JsonNode listPrompts() throws Exception {
        return send("GET", "/prompts", null);
    }

    public JsonNode getPrompt(String promptId) throws Exception {
        return send("GET", "/prompts/" + promptId, null);
    }

    public JsonNode createPrompt(String name, String prompt, String useFor, String description, boolean isActive,
                                 boolean inUse) throws Exception {
        return send("POST", "/prompts", promptBody(name, prompt, useFor, description, isActive, inUse));
    }

    public JsonNode updatePrompt(String promptId, String name, String prompt, String useFor, String description,
                                 boolean isActive, boolean inUse) throws Exception {
        return send("PUT", "/prompts/" + promptId, promptBody(name, prompt, useFor, description, isActive, inUse));
    }

    private Map<String, Object> promptBody(String name, String prompt, String useFor, String description,
                                           boolean isActive, boolean inUse) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("prompt", prompt);
        body.put("use_for", useFor);
        body.put("description", description);
        body.put("is_active", isActive);
        body.put("in_use", inUse);
        return body;
    }
}
