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
import java.util.Map;

import static com.aniruddho_roy.delete.delete.additional.Constants.*;

final class ApiRequest {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(CONNECT_TIMEOUT_SECONDS)).build();

    static JsonNode postPublic(String path, Map<String, ?> body) throws Exception {
        return request("POST", path, body, null, REQUEST_TIMEOUT_SECONDS);
    }

    static JsonNode send(String method, String path, Map<String, ?> body) throws Exception {
        return request(method, path, body, TokenStorage.getToken(), REQUEST_TIMEOUT_SECONDS);
    }

    static JsonNode sendAuthenticated(String method, String path, Map<String, ?> body) throws Exception {
        return sendAuthenticated(method, path, body, REQUEST_TIMEOUT_SECONDS);
    }

    static JsonNode sendAuthenticated(String method, String path, Map<String, ?> body, int timeoutSeconds)
            throws Exception {
        String token = TokenStorage.getToken();
        if (token == null || token.isBlank()) throw new Exception("Please sign in first.");
        return request(method, path, body, token, timeoutSeconds);
    }

    private static JsonNode request(String method, String path, Map<String, ?> body, String token, int timeoutSeconds)
            throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(API_SERVER_URL + path))
                .timeout(Duration.ofSeconds(timeoutSeconds));
        if (token != null && !token.isBlank()) request.header("Authorization", "Bearer " + token);

        var payload = HttpRequest.BodyPublishers.noBody();
        if (body != null) {
            request.header("Content-Type", "application/json");
            payload = HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body));
        }
        var response = CLIENT.send(request.method(method, payload).build(), HttpResponse.BodyHandlers.ofString());
        int status = response.statusCode();
        if (status == 401 && token != null && !token.isBlank()) throw new Exception("Your session expired. Please sign in again.");
        if (status == 402) throw new Exception("Not enough AI credits.");

        JsonNode data;
        try {
            data = response.body().isBlank() ? JSON.createObjectNode() : JSON.readTree(response.body());
        } catch (JsonProcessingException error) {
            throw new Exception("The server returned an invalid response (HTTP " + status + ").", error);
        }
        if (status < 200 || status >= 300) {
            JsonNode detail = data.path("detail");
            if (detail.isArray() && !detail.isEmpty()) detail = detail.get(0).path("msg");
            if (detail.isTextual() && !detail.asText().isBlank()) throw new Exception(detail.asText());
            throw new Exception("Request failed (HTTP " + status + ").");
        }
        return data;
    }

    static String page(String path, Integer limit, Integer offset) {
        if (limit != null) path += (path.contains("?") ? "&" : "?") + "limit=" + limit;
        if (offset != null) path += (path.contains("?") ? "&" : "?") + "offset=" + offset;
        return path;
    }
}
