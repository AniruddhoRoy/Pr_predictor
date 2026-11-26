package com.aniruddho_roy.delete.delete.api;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;

import static com.aniruddho_roy.delete.delete.api.ApiRequest.page;
import static com.aniruddho_roy.delete.delete.api.ApiRequest.send;

public class ConversationApi {
    public JsonNode listConversations() throws Exception {
        return send("GET", "/conversation", null);
    }

    public JsonNode listDirectMessages(String userId, Integer limit, Integer offset) throws Exception {
        return send("GET", page("/conversation/users/" + userId + "/messages", limit, offset), null);
    }

    public JsonNode sendDirectMessage(String userId, String body) throws Exception {
        return send("POST", "/conversation/users/" + userId + "/messages", Map.of("body", body));
    }

    public JsonNode listProjectMessages(String projectId, Integer limit, Integer offset) throws Exception {
        return send("GET", page("/conversation/projects/" + projectId + "/messages", limit, offset), null);
    }

    public JsonNode sendProjectMessage(String projectId, String body) throws Exception {
        return send("POST", "/conversation/projects/" + projectId + "/messages", Map.of("body", body));
    }

    public JsonNode getMessage(String messageId) throws Exception {
        return send("GET", "/conversation/messages/" + messageId, null);
    }

    public JsonNode editMessage(String messageId, String body) throws Exception {
        return send("PUT", "/conversation/messages/" + messageId, Map.of("body", body));
    }

    public void deleteMessage(String messageId) throws Exception {
        send("DELETE", "/conversation/messages/" + messageId, null);
    }
}
