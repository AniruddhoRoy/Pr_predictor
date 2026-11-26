package com.aniruddho_roy.delete.delete.api;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static com.aniruddho_roy.delete.delete.api.ApiRequest.page;
import static com.aniruddho_roy.delete.delete.api.ApiRequest.send;

public class SupportApi {
    public JsonNode listTickets(String status, Integer limit, Integer offset) throws Exception {
        String path = "/support";
        if (status != null && !status.isBlank()) {
            path += "?status=" + URLEncoder.encode(status, StandardCharsets.UTF_8);
        }
        return send("GET", page(path, limit, offset), null);
    }

    public JsonNode createTicket(String subject, String message) throws Exception {
        Map<String, String> body = new HashMap<>();
        if (subject != null && !subject.isBlank()) body.put("subject", subject);
        body.put("message", message);
        return send("POST", "/support", body);
    }

    public JsonNode getTicket(String supportId) throws Exception {
        return send("GET", "/support/" + supportId, null);
    }

    /** Only admins can change a ticket's status. */
    public JsonNode updateTicketStatus(String supportId, String status) throws Exception {
        return send("PUT", "/support/" + supportId, Map.of("status", status));
    }

    public JsonNode listMessages(String supportId, Integer limit, Integer offset) throws Exception {
        return send("GET", page("/support/" + supportId + "/messages", limit, offset), null);
    }

    public JsonNode sendMessage(String supportId, String message) throws Exception {
        return send("POST", "/support/" + supportId + "/messages", Map.of("message", message));
    }
}
